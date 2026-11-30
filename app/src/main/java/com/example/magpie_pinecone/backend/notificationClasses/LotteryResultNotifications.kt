package com.example.magpie_pinecone.backend.notificationClasses

import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/*
 * LotteryResultNotifications.kt builds the notifications entrants receive when a lottery is drawn.
 * Winners are told they won and losers are told they were not picked. Both include the
 * campsite details so the entrant knows which lottery the notification is about.
 *
 * Supports US 01.03.01 (win) and US 01.03.02 (loss).
 */

/**
 * The entrants on the waitlist who were not picked as winners.
 *
 * @param entrants Everyone on the lottery's waitlist.
 * @param winners The entrants picked as winners.
 */
internal fun lotteryLosers(entrants: List<Entrant>, winners: List<Entrant>): List<Entrant> {
    val winnerIds = winners.map { it.id }
    return entrants.filter { it.id !in winnerIds }
}

/**
 * Formats two dates as "Jul 1, 2027 - Jul 5, 2027", or "Dates not set" if either is missing.
 */
internal fun formatDateRange(start: Date?, end: Date?): String {
    if (start == null || end == null) {
        return "Dates not set"
    }
    val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return "${dateFormat.format(start)} - ${dateFormat.format(end)}"
}

/**
 * The campsite details shown in a result notification: each campsite's
 * name and location, and the dates of the stay.
 */
internal fun lotteryDetails(lottery: Lottery): String {
    // "Sample Campsite (Jasper, AB)" for each campsite in the lottery
    val campsiteNames = lottery.campsites.map { campsite ->
        val name = campsite.name.ifBlank { "Unnamed campsite" }
        if (campsite.location.isBlank()) {
            name
        } else {
            "$name (${campsite.location})"
        }
    }

    val campsiteLine = when (campsiteNames.size) {
        0 -> "Campsite: Not listed"
        1 -> "Campsite: ${campsiteNames[0]}"
        else -> "Campsites: ${campsiteNames.joinToString(", ")}"
    }

    val datesLine = "Dates: ${formatDateRange(lottery.activeStartDate, lottery.activeEndDate)}"

    return "$campsiteLine\n$datesLine"
}

/** Title of the notification sent to winners. */
internal const val LOTTERY_WIN_TITLE = "You won the campsite lottery!"

/** Title of the notification sent to entrants who were not picked. */
internal const val LOTTERY_LOSS_TITLE = "Campsite lottery results"

/**
 * The message sent to winners, with the campsite details and when to reserve by.
 */
internal fun lotteryWinMessage(lottery: Lottery): String {
    var message = "Congratulations! You were picked in the lottery.\n\n${lotteryDetails(lottery)}\n\n"

    // Tell them the deadline to reserve, if the owner set one
    val bookingEnd = lottery.bookingEndDate
    if (bookingEnd != null) {
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        message += "Reserve your dates in the app by ${dateFormat.format(bookingEnd)}."
    } else {
        message += "Open the app to reserve your dates."
    }

    return message
}

/**
 * The message sent to entrants who were not picked, with the campsite details.
 */
internal fun lotteryLossMessage(lottery: Lottery): String {
    return "Sorry, you were not picked in this lottery.\n\n${lotteryDetails(lottery)}\n\n" +
            "You can still enter other campsite lotteries."
}

/**
 * The send ID shared by all win (or all loss) notifications of one lottery.
 * It is built from the lottery's ID, so drawing the same lottery again gives the
 * same notification IDs and nobody gets a second copy.
 */
internal fun lotteryResultSendId(lotteryId: String, won: Boolean): UUID {
    val result = if (won) "win" else "loss"
    return UUID.nameUUIDFromBytes("lottery-$result-$lotteryId".toByteArray())
}

/**
 * Builds one notification for every entrant on the waitlist:
 * a win notification for each winner and a loss notification for everyone else.
 *
 * @param lottery The lottery that was drawn.
 * @param entrants Everyone on the lottery's waitlist.
 * @param winners The entrants picked as winners.
 */
internal fun buildLotteryResultNotifications(
    lottery: Lottery,
    entrants: List<Entrant>,
    winners: List<Entrant>
): List<Notification> {
    // A Notification needs a lottery ID and a sender (the owner), so send nothing without them
    if (lottery.id.isBlank() || lottery.ownerId.isBlank()) {
        return emptyList()
    }

    val notifications = mutableListOf<Notification>()

    // One "you won" notification per winner
    for (winner in winners) {
        if (winner.id.isNotBlank()) {
            notifications.add(
                Notification(
                    sendId = lotteryResultSendId(lottery.id, won = true),
                    senderId = lottery.ownerId,
                    lotteryId = lottery.id,
                    recipientId = winner.id,
                    title = LOTTERY_WIN_TITLE,
                    message = lotteryWinMessage(lottery)
                )
            )
        }
    }

    // One "not picked" notification per losing entrant
    for (loser in lotteryLosers(entrants, winners)) {
        if (loser.id.isNotBlank()) {
            notifications.add(
                Notification(
                    sendId = lotteryResultSendId(lottery.id, won = false),
                    senderId = lottery.ownerId,
                    lotteryId = lottery.id,
                    recipientId = loser.id,
                    title = LOTTERY_LOSS_TITLE,
                    message = lotteryLossMessage(lottery)
                )
            )
        }
    }

    return notifications
}