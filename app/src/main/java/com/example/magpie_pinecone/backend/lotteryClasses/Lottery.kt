package com.example.magpie_pinecone.backend.lotteryClasses

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import java.util.Calendar

import java.util.Date


/**
 * Encapsulates the Firestore document id, and information associated with a lottery.
 * Provides functionality to generate winners.
 * Used in Owner workflow.
 *
 * @property id The unique id of this lottery
 * @property campsites The campsites associated with this lottery.
 * @property waitlist The waitlist associated with this lottery.
 * @property activeStartDate The date that marks the start of the active period of this lottery.
 * @property activeEndDate The date that marks the end of the active period of this lottery.
 * @property registrationStartDate The date that marks the start of the registration period of this lottery.
 * @property registrationEndDate The date that marks the end of the registration period of this lottery.
 * @property bookingStartDate The date that marks the start of the booking period of this lottery.
 * @property bookingEndDate The date that marks the end of the booking period of this lottery.
 * @property numberOfWinners The number of winners that can be selected by this lottery.
 * @property winners The list of winners selected by the lottery.
 * @property waitlistCapacity The capacity of the waitlist associated with this lottery, or null if the waitlist has no capacity.
 * @property acceptedOwnerIds Other owners who accepted an invitation because their campsite is in this lottery.
 * @property declinedEntrantIds Winners who declined their reservation, giving up their right to reserve.
 * @constructor Creates a Lottery class
 */

data class Lottery (
    var id: String = "",
    var ownerId: String = "",
    var campsites: MutableList<Campsite> = mutableListOf<Campsite>(),
    var activeStartDate: Date? = null,
    var activeEndDate: Date? = null,
    var registrationStartDate: Date? = null,
    var registrationEndDate: Date? = null,
    var bookingStartDate: Date? = null,
    var bookingEndDate: Date? = null,
    var numberOfWinners: Int = 1,
    var waitlistCapacity: Int? = null,
    var waitlist: MutableList<Entrant> = mutableListOf<Entrant>(),
    var winners: List<Entrant> = listOf<Entrant>(),
    var acceptedOwnerIds: MutableList<String> = mutableListOf(),
    var declinedEntrantIds: MutableList<String> = mutableListOf(),
) {

    /**
     * Uses the waitlist attribute to generate the random order of winners, then select the first n (n is the number of winners)
     * Updates the winners property to reflect the selection
     */
    fun generateWinners(): List<Entrant>{

        val randomChoice = waitlist.shuffled().take(numberOfWinners)
        winners = randomChoice
        return randomChoice

    }
}

/**
 * Whether a waitlist with [count] entrants is full, given its [capacity].
 * A null capacity means there is no limit, so the waitlist is never full.
 * If the capacity was lowered by the owner below the current count, the waitlist is also full.
 */
internal fun isWaitlistFull(count: Int, capacity: Int?): Boolean {
    return capacity != null && count >= capacity
}

/**
 * Whether entrants can join the waitlist of [lottery] at [now].
 * Registration is open from its start date until its end date.
 * A lottery with no registration end date is treated as closed, because its winners can never be drawn.
 */
internal fun isRegistrationOpen(lottery: Lottery, now: Date = Date()): Boolean {
    val start = lottery.registrationStartDate
    val end = lottery.registrationEndDate ?: return false

    // Registration has started (or has no start date) and has not ended yet
    val hasStarted = start == null || !now.before(start)
    val hasEnded = !now.before(end)   // Same rule the winner draw uses

    return hasStarted && !hasEnded
}

/**
 * Whether a winner of [lottery] can reserve at [now].
 * Booking is open from the start of the booking start day until the end of the booking end day.
 * A missing date means that side of the period has no limit (older lotteries).
 */
internal fun isBookingOpen(lottery: Lottery, now: Date = Date()): Boolean {
    val start = lottery.bookingStartDate
    val end = lottery.bookingEndDate

    val hasStarted = start == null || !now.before(start)

    // The booking end day counts as a full day, so compare with the very end of that day
    val hasEnded = end != null && now.after(endOfDay(end))

    return hasStarted && !hasEnded
}

/**
 * Returns the last millisecond of the day of [date].
 */
private fun endOfDay(date: Date): Date {
    val calendar = Calendar.getInstance()
    calendar.time = date
    calendar.set(Calendar.HOUR_OF_DAY, 23)
    calendar.set(Calendar.MINUTE, 59)
    calendar.set(Calendar.SECOND, 59)
    calendar.set(Calendar.MILLISECOND, 999)
    return calendar.time
}

/**
 * The campsites of [lottery] that entrants can see and enter (US 02.04.08).
 * A campsite counts if it belongs to the lottery's creator, or if its owner accepted the invitation.
 * Campsites whose owner hasn't accepted yet are left out.
 */
fun confirmedCampsites(lottery: Lottery): List<Campsite> {
    return lottery.campsites.filter { campsite ->
        campsite.ownerId.isBlank() ||                     // Older data with no owner saved: keep it
                campsite.ownerId == lottery.ownerId ||    // The creator's own campsite
                campsite.ownerId in lottery.acceptedOwnerIds   // A partner who accepted
    }
}
