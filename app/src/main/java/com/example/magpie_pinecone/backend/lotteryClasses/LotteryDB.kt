package com.example.magpie_pinecone.backend.lotteryClasses


import android.util.Log
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.google.firebase.Firebase
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.tasks.await
import java.util.Collections
import java.util.Date
import com.example.magpie_pinecone.backend.notificationClasses.NotificationDB
import com.example.magpie_pinecone.backend.notificationClasses.buildLotteryResultNotifications
import com.google.firebase.firestore.SetOptions


/*
 * LotteryDB.kt handles Firestore reads and writes for lotteries, waitlists and winners.
 */

/**
 * Provides actions for interfacing with the lottery database and the lottery winners.
 */
class LotteryDB(
    private val db: FirebaseFirestore = Firebase.firestore
) {
    private val lotteriesRef = db.collection("lotteries")
    private val lotteryWinnersRef = db.collection("lotteryWinners")
    private val drawingLotteryIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val notificationDB = NotificationDB(db)

    /**
     * Reads the current waitlist document IDs after checking the selected lottery's owner.
     * An empty list means the query succeeded. A failed read is propagated to the caller.
     */
    suspend fun getWaitlistEntrantIds(lotteryId: String, ownerId: String): List<String> {
        require(lotteryId.isNotBlank() && '/' !in lotteryId) { "A valid lottery ID is required" }
        require(ownerId.isNotBlank() && '/' !in ownerId) { "A valid owner ID is required" }

        val lottery = lotteriesRef.document(lotteryId)
        val snapshot = lottery.get(Source.SERVER).await()
        if (!snapshot.exists() || snapshot.get("ownerId") != ownerId) {
            throw SecurityException("Only the lottery owner can read this waitlist for a notification")
        }
        return lottery.collection("waitlistEntrants").get(Source.SERVER).await().documents.map { it.id }
    }

    /**
     * Adds a [lottery] to this lottery database.
     */
    fun addLottery(lottery: Lottery): Unit{
        val document = lotteriesRef.document()
        lottery.id = document.id

        document.set(lottery)
            .addOnSuccessListener {
                Log.d("LotteryDB", "Lottery added with ID: ${lottery.id}")
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to add lottery", exception)
            }
    }

    /**
     * Deletes the specified [lottery] based on Firestore id from this lottery database. Only attempts deletion if the specified lottery currently exists in this lottery database.
     */
    fun deleteLottery(lottery: Lottery): Unit{
        if (lottery.id.isEmpty()) {
            Log.e("LotteryDB", "Cannot delete lottery with empty ID")
            return
        }

        lotteriesRef.document(lottery.id).delete()
            .addOnSuccessListener {
                Log.d("LotteryDB", "Lottery deleted: ${lottery.id}")
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to delete lottery", exception)
            }
    }

    /* The following function was modified by Antigravity, with prompt:
        "Fix the race condition in LotteryDB.drawWinnersIfReady using firebase transactions"
     */

    /**
     * Draws the winners of a [lottery] once its registration period has ended.
     * Winners are picked only from the waitlist, and never more than numberOfWinners.
     * Uses a Firestore transaction so concurrent devices cannot draw duplicate or conflicting winners.
     * Every entrant on the waitlist is then notified whether they won or lost.
     */
    fun drawWinnersIfReady(
        lottery: Lottery,
        onComplete: (List<Entrant>?) -> Unit = {}
    ) {
        // Fast local guard; the authoritative check runs inside the Firestore transaction below
        if (!isReadyToDrawWinners(lottery)) {
            onComplete(null)
            return
        }

        if (!drawingLotteryIds.add(lottery.id)) {
            onComplete(null)
            return
        }

        val lotteryRef = lotteriesRef.document(lottery.id)

        // Read the authoritative waitlist from the server rather than local cache
        lotteryRef.collection("waitlistEntrants")
            .get(Source.SERVER)
            .addOnSuccessListener { waitlistSnapshot ->
                val entrants = waitlistSnapshot.documents.mapNotNull { document ->
                    document.toObject(Entrant::class.java)?.apply {
                        if (id.isEmpty()) id = document.id
                    }
                }

                if (entrants.isEmpty()) {
                    drawingLotteryIds.remove(lottery.id)
                    onComplete(emptyList())
                    return@addOnSuccessListener
                }

                db.runTransaction { transaction ->
                    val serverSnapshot = transaction.get(lotteryRef)
                    val serverLottery = serverSnapshot.toObject(Lottery::class.java)
                        ?.also { it.id = serverSnapshot.id }
                        ?: return@runTransaction null

                    if (!isReadyToDrawWinners(serverLottery)) {
                        return@runTransaction null
                    }

                    val chosenWinners = selectLotteryWinners(
                        entrants = entrants,
                        numberOfWinners = serverLottery.numberOfWinners
                    )
                    if (chosenWinners.isEmpty()) {
                        return@runTransaction emptyList<Entrant>()
                    }

                    val updatedLottery = serverLottery.copy(winners = chosenWinners)
                    transaction.update(lotteryRef, "winners", chosenWinners)

                    for (winner in chosenWinners) {
                        val winnerDocRef = if (winner.id.isNotBlank() && '/' !in winner.id) {
                            lotteryWinnersRef.document("${lottery.id}_${winner.id}")
                        } else {
                            lotteryWinnersRef.document()
                        }
                        transaction.set(
                            winnerDocRef,
                            LotteryWinner(
                                id = winnerDocRef.id,
                                entrant = winner,
                                lottery = updatedLottery,
                                campsites = serverLottery.campsites
                            )
                        )
                    }

                    chosenWinners
                }
                    .addOnSuccessListener { drawnWinners ->
                        if (drawnWinners != null) {
                            lottery.winners = drawnWinners
                            if (drawnWinners.isNotEmpty()) {
                                // Tell every entrant on the waitlist whether they won or lost (US 01.03.01, US 01.03.02)
                                val notifications = buildLotteryResultNotifications(lottery, entrants, drawnWinners)
                                for (notification in notifications) {
                                    notificationDB.sendLotteryResult(notification)
                                }
                            }
                        }
                        drawingLotteryIds.remove(lottery.id)
                        onComplete(drawnWinners)
                    }
                    .addOnFailureListener { exception ->
                        Log.e("LotteryDB", "Failed to draw winners for lottery ${lottery.id}", exception)
                        drawingLotteryIds.remove(lottery.id)
                        onComplete(null)
                    }
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to read waitlist for lottery ${lottery.id}", exception)
                drawingLotteryIds.remove(lottery.id)
                onComplete(null)
            }
    }

    /**
     * Saves the owner's edits to [lottery] (US 02.04.06).
     * Only the fields the owner can edit are written. Winners, partner owners who accepted,
     * and winners who declined are left alone, so an edit made on an old copy can't erase them.
     */
    fun updateLottery(lottery: Lottery): Unit{
        if (lottery.id.isEmpty()) {
            Log.e("LotteryDB", "Cannot update lottery with empty ID")
            return
        }

        lotteriesRef.document(lottery.id)
            .set(
                lottery,
                // mergeFields = only write these fields, keep every other field as it is in Firestore
                SetOptions.mergeFields(
                    "campsites",
                    "numberOfWinners",
                    "waitlistCapacity",
                    "registrationStartDate",
                    "registrationEndDate",
                    "bookingStartDate",
                    "bookingEndDate",
                    "activeStartDate",
                    "activeEndDate"
                )
            )
            .addOnSuccessListener {
                Log.d("LotteryDB", "Lottery updated: ${lottery.id}")
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to update lottery", exception)
            }
    }

    fun readLottery(lotteryId: String, onResult: (Lottery?) -> Unit): Unit {

        lotteriesRef.document(lotteryId).get()
            .addOnSuccessListener { snapshot ->

                // This line turns it back into an actual object
                val lottery = snapshot.toObject<Lottery>()
                lottery?.id = snapshot.id
                onResult(lottery)


            }

            .addOnFailureListener { onResult(null) }
    }

    /**
     * Get all lotteries in the Firestore.
     */
    fun getAllLotteries(onResult: (List<Lottery>) -> Unit) {
        lotteriesRef.get()
            .addOnSuccessListener { snapshot ->
                onResult(snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Lottery::class.java)?.also { it.id = doc.id }
                })
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    /**
     * Get all lotteries associated with an owner in the Firestore.
     */
    fun getLotteriesByOwner(ownerId: String, onResult: (List<Lottery>) -> Unit) {
        lotteriesRef
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->
                val ownerLotteries = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Lottery::class.java)?.also { it.id = doc.id }
                }
                onResult(ownerLotteries)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }


    /* The following functions getAcceptedLotteriesByOwner, acceptLotteryInvite, and declineLotteryInvite were made with Cursor with prompt:
    * "when an owner did not make a lottery
    * but their campsite is in a lottery send them a notification where
    * they can accept or decline the lottery,
    * if they accept then show it as part of their lottery,
    * if they decline remove it from the lottery.
    * Build the notification off of the original class.", 2026-11-29
    * */


    /**
     * Get all lotteries created by other owners that [ownerId] accepted an invitation to.
     */
    fun getAcceptedLotteriesByOwner(ownerId: String, onResult: (List<Lottery>) -> Unit) {
        lotteriesRef
            .whereArrayContains("acceptedOwnerIds", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->
                val acceptedLotteries = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Lottery::class.java)?.also { it.id = doc.id }
                }
                onResult(acceptedLotteries)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    /**
     * Accepts a lottery invitation, so the lottery shows in [ownerId]'s lotteries.
     */
    fun acceptLotteryInvite(lotteryId: String, ownerId: String) {
        lotteriesRef.document(lotteryId)
            .update("acceptedOwnerIds", FieldValue.arrayUnion(ownerId))
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to accept lottery invite", exception)
            }
    }

    /**
     * Declines a lottery invitation by removing the campsite with [campsiteId] from the lottery.
     */
    fun declineLotteryInvite(lotteryId: String, campsiteId: String) {
        readLottery(lotteryId) { lottery ->
            if (lottery == null) {
                return@readLottery
            }
            lottery.campsites.removeAll { it.ID == campsiteId }
            updateLottery(lottery)
        }
    }

    /**
     * Get all lotteries associated with an entrant in the Firestore.
     */
    fun getLotteriesByEntrant(entrantId: String, onResult: (List<Lottery>) -> Unit) {
        // made the waitlist as a subcollection so getting by entrant id is more annoying, need to check every waitlist
        db.collectionGroup("waitlistEntrants")
            .whereEqualTo("id", entrantId)
            .get()
            .addOnSuccessListener { snapshot ->

                // ids of the lotteries that have this entrantid in the waitlist
                val lotteryIds = snapshot.documents.mapNotNull { it.reference.parent.parent?.id }

                if (lotteryIds.isEmpty()) {
                    onResult(emptyList())
                    return@addOnSuccessListener
                }
                lotteriesRef
                    // gets the lottery ids (capped at 30 at one time)
                    .whereIn(FieldPath.documentId(), lotteryIds.take(30))
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val entrantLotteries = snapshot.documents.mapNotNull { doc ->
                            doc.toObject(Lottery::class.java)?.also { it.id = doc.id }
                        }
                        onResult(entrantLotteries)
                    }
                    .addOnFailureListener { onResult(emptyList()) }
            }

            // wasnt working before, needed index to do a whereIn search, wasnt setup properly but now is
            .addOnFailureListener {
                Log.e("LotteryDB", "getLotteriesByEntrant failed", it)
                onResult(emptyList()) }
    }

    /**
     * Gets the number of entrants in the waitlist of the lottery with [lotteryId] in the Firestore.
     * [onResult] passes null if the count could not be read, so callers don't mistake a
     * failed read for an empty waitlist.
     */
    fun getWaitlistCount(lotteryId: String, onResult: (Int?) -> Unit) {
        lotteriesRef.document(lotteryId).collection("waitlistEntrants")
            .count()
            .get(AggregateSource.SERVER)
            .addOnSuccessListener { snapshot ->
                val waitlistCount = snapshot.count.toInt()
                onResult(waitlistCount)
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to count waitlist entrants", exception)
                onResult(null)
            }
    }

    /**
     * Adds [entrant] to the waitlist of the [lottery], unless the waitlist is full.
     *
     * The capacity is read from Firestore and not from [lottery], because the lottery object
     * on screen could be out of date if the owner just changed the capacity.
     *
     * [onResult] passes true if the entrant is on the waitlist, or false if it is full or something failed.
     */
    fun addEntrant(lottery: Lottery, entrant: Entrant, onResult: (Boolean) -> Unit = {}) {
//        Makes a waitlist of entrants subcollection then stores (sets) an entrant if checks pass
        val lotteryRef = lotteriesRef.document(lottery.id)
        val entrantRef = lotteryRef.collection("waitlistEntrants").document(entrant.id)

        fun write() {
            entrantRef.set(entrant)
                .addOnSuccessListener{ onResult(true) }
                .addOnFailureListener { exception ->
                    Log.e("LotteryDB", "Failed to add entrant to waitlist", exception)
                    onResult(false)
                }
        }

        lotteryRef.get()
            .addOnSuccessListener { lotterySnapshot ->
                if (!lotterySnapshot.exists()) {
                    onResult(false)
                    return@addOnSuccessListener
                }

                // Only let entrants join while registration is open (US 01.01.06, US 02.04.03).
                // The dates are read from Firestore, so an old lottery on screen can't get around this.
                val serverLottery = lotterySnapshot.toObject(Lottery::class.java)
                if (serverLottery == null || !isRegistrationOpen(serverLottery)) {
                    onResult(false)
                    return@addOnSuccessListener
                }

                val capacity = lotterySnapshot.getLong("waitlistCapacity")?.toInt()

                // Capacity is null -> no limit -> add entrant
                if (capacity == null) {
                    write()
                    return@addOnSuccessListener
                }

                getWaitlistCount(lottery.id) { count ->
                    if (count == null || isWaitlistFull(count, capacity)) {
                        onResult(false)
                    } else {
                        write()
                    }
                }
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to read lottery capacity", exception)
                onResult(false)
            }
    }

    fun removeEntrant(lottery: Lottery, entrant: Entrant){
        lotteriesRef.document(lottery.id).collection("waitlistEntrants").document(entrant.id).delete()
    }

    /**
     * Records that the entrant with [entrantId] declined their win in the lottery with [lotteryId].
     * They give up their right to reserve, so the home screen stops offering Reserve (US 01.04.03).
     * [onResult] passes true if it was saved, or false if it failed.
     */
    fun declineWin(lotteryId: String, entrantId: String, onResult: (Boolean) -> Unit = {}) {
        if (lotteryId.isBlank() || entrantId.isBlank()) {
            onResult(false)
            return
        }

        // arrayUnion adds the ID only once, even if Decline is pressed twice
        lotteriesRef.document(lotteryId)
            .update("declinedEntrantIds", FieldValue.arrayUnion(entrantId))
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to decline lottery win", exception)
                onResult(false)
            }
    }

    fun viewEntrants(lotteryId: String, onResult: (List<Entrant>) -> Unit): Unit{
        lotteriesRef.document(lotteryId).collection("waitlistEntrants").get()

            .addOnSuccessListener {snapshot ->
                val entrants = snapshot.documents.mapNotNull { document -> document.toObject(Entrant::class.java) }
                onResult(entrants)
            }

            .addOnFailureListener {exception ->
                Log.e("LotteryDB", "Failed to read entrants", exception)
                onResult(emptyList())}

    }

    /**
     * Adds a [lotteryWinner] to the lotteryWinners database.
     */
    fun addLotteryWinner(lotteryWinner: LotteryWinner): Unit{
        lotteryWinnersRef.add(lotteryWinner)
    }

    /**
     * Deletes the specified [lotteryWinner] based on Firestore id from this lottery database. Only attempts deletion if the specified lottery currently exists in this lottery database.
     */
    fun deleteLotteryWinner(lotteryWinner: LotteryWinner): Unit{
        lotteryWinnersRef.document(lotteryWinner.id).delete()
    }

    /**
     * Takes the entrant with [entrantId] off every lottery waitlist (US 03.02.01).
     * Used when an admin removes a profile, so a removed user can't be drawn as a winner.
     */
    fun removeEntrantFromAllWaitlists(entrantId: String) {
        if (entrantId.isBlank()) {
            return
        }

        // Same search getLotteriesByEntrant uses: every waitlist entry with this entrant's ID
        db.collectionGroup("waitlistEntrants")
            .whereEqualTo("id", entrantId)
            .get()
            .addOnSuccessListener { snapshot ->
                snapshot.documents.forEach { document ->
                    document.reference.delete()
                }
            }
            .addOnFailureListener { exception ->
                Log.e("LotteryDB", "Failed to remove entrant from waitlists", exception)
            }
    }

    /**
     * Takes the campsite with [campsiteID] out of every lottery (US 03.01.01).
     * A lottery left with no campsites is deleted, since nothing can be won any more.
     * Lotteries created by [skipOwnerId] are left alone (they are being deleted anyway).
     */
    fun removeCampsiteFromAllLotteries(campsiteID: String, skipOwnerId: String = "") {
        if (campsiteID.isBlank()) {
            return
        }

        getAllLotteries { lotteries ->
            lotteries
                .filter { lottery -> skipOwnerId.isBlank() || lottery.ownerId != skipOwnerId }
                .filter { lottery -> lottery.campsites.any { it.ID == campsiteID } }
                .forEach { lottery ->
                    lottery.campsites.removeAll { it.ID == campsiteID }

                    if (lottery.campsites.isEmpty()) {
                        deleteLottery(lottery)
                    } else {
                        updateLottery(lottery)
                    }
                }
        }
    }

    /**
     * Deletes every lottery created by the owner with [ownerId] (US 03.07.01).
     */
    fun deleteLotteriesByOwner(ownerId: String) {
        if (ownerId.isBlank()) {
            return
        }

        getLotteriesByOwner(ownerId) { lotteries ->
            lotteries.forEach { lottery ->
                deleteLottery(lottery)
            }
        }
    }
}


/**
 * Picks the lottery an entrant would enter from the campsite details screen.
 *
 * Only lotteries including campsite are considered. If several do, the one whose registration
 * period is open [now] is picked, otherwise the first match is picked.
 *
 * Returns null if no lottery includes the campsite.
 */
fun pickLotteryForCampsite(
    lotteries: List<Lottery>,
    campsiteID: String,
    now: Date = Date()
): Lottery? {
    val matching = lotteries.filter { lottery ->
        lottery.campsites.any { it.ID == campsiteID }
    }

    return matching.firstOrNull { lottery ->
        val start = lottery.registrationStartDate
        val end = lottery.registrationEndDate
        // Registration is over once "now" reaches the end date
        start != null && end != null && !now.before(start) && now.before(end)
    } ?: matching.firstOrNull()
}

/**
 * Returns true if [lottery] has an ID, its registration period has ended at [now],
 * and no winners have been drawn yet.
 */
internal fun isReadyToDrawWinners(
    lottery: Lottery,
    now: Date = Date()
): Boolean {
    val registrationEnd = lottery.registrationEndDate ?: return false
    if (lottery.id.isBlank() || '/' in lottery.id) {
        return false
    }
    if (now.before(registrationEnd)) {
        return false
    }
    return lottery.winners.isEmpty()
}

/**
 * Randomly selects up to [numberOfWinners] unique entrants from [entrants].
 */
internal fun selectLotteryWinners(
    entrants: List<Entrant>,
    numberOfWinners: Int
): List<Entrant> {
    if (entrants.isEmpty() || numberOfWinners <= 0) {
        return emptyList()
    }
    return entrants.shuffled().take(numberOfWinners)
}