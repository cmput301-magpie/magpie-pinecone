package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import com.example.magpie_pinecone.backend.notificationClasses.LOTTERY_LOSS_TITLE
import com.example.magpie_pinecone.backend.notificationClasses.LOTTERY_WIN_TITLE
import com.example.magpie_pinecone.backend.notificationClasses.buildLotteryResultNotifications
import com.example.magpie_pinecone.backend.notificationClasses.formatDateRange
import com.example.magpie_pinecone.backend.notificationClasses.lotteryDetails
import com.example.magpie_pinecone.backend.notificationClasses.lotteryLosers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class LotteryResultNotificationsTests {

    // Sample entrants and lottery used by every test
    private val winner = Entrant(id = "abc123", name = "Baby Gronk")
    private val loser1 = Entrant(id = "def456", name = "Rizz Person")
    private val loser2 = Entrant(id = "ghi789", name = "Sad Person")

    private val start = Date(1_800_000_000_000)
    private val end = Date(1_800_000_000_000 + 4 * 86_400_000L)   // 4 days later

    private val lottery = Lottery(
        id = "lottery123",
        ownerId = "owner123",
        campsites = mutableListOf(Campsite(ID = "camp123", name = "Sample Campsite", location = "Jasper, AB")),
        activeStartDate = start,
        activeEndDate = end
    )

    @Test
    fun losers_areEntrantsNotPicked() {
        val losers = lotteryLosers(listOf(winner, loser1, loser2), listOf(winner))

        assertEquals(listOf("def456", "ghi789"), losers.map { it.id })
    }

    @Test
    fun losers_noWinners_everyoneLoses() {
        assertEquals(2, lotteryLosers(listOf(loser1, loser2), emptyList()).size)
    }

    @Test
    fun details_includeCampsiteLocationAndDates() {
        val details = lotteryDetails(lottery)

        // Campsite info is included so the entrant isn't confused about which lottery it is
        assertTrue(details.contains("Sample Campsite"))
        assertTrue(details.contains("Jasper, AB"))
        assertTrue(details.contains(formatDateRange(start, end)))
    }

    @Test
    fun dateRange_missingDate_saysNotSet() {
        assertEquals("Dates not set", formatDateRange(null, end))
    }

    @Test
    fun notifications_winnerGetsWinMessage() {
        val notifications = buildLotteryResultNotifications(lottery, listOf(winner, loser1), listOf(winner))
        val toWinner = notifications.first { it.recipientId == "abc123" }

        assertEquals(LOTTERY_WIN_TITLE, toWinner.title)
        assertTrue(toWinner.message.contains("Sample Campsite"))
    }

    @Test
    fun notifications_losersGetLossMessage() {
        val notifications = buildLotteryResultNotifications(lottery, listOf(winner, loser1, loser2), listOf(winner))

        // Every losing entrant gets the loss notification with the campsite info
        for (id in listOf("def456", "ghi789")) {
            val toLoser = notifications.first { it.recipientId == id }
            assertEquals(LOTTERY_LOSS_TITLE, toLoser.title)
            assertTrue(toLoser.message.contains("Sample Campsite"))
        }
    }

    @Test
    fun notifications_everyEntrantGetsExactlyOne() {
        val notifications = buildLotteryResultNotifications(lottery, listOf(winner, loser1, loser2), listOf(winner))

        assertEquals(3, notifications.size)
        assertEquals(3, notifications.map { it.recipientId }.distinct().size)
    }

    @Test
    fun notifications_drawnTwice_haveSameIds() {
        // Same IDs means a second draw overwrites instead of sending duplicates
        val first = buildLotteryResultNotifications(lottery, listOf(winner, loser1), listOf(winner))
        val second = buildLotteryResultNotifications(lottery, listOf(winner, loser1), listOf(winner))

        assertEquals(first.map { it.id }, second.map { it.id })
    }

    @Test
    fun notifications_missingOwner_sendsNothing() {
        val noOwner = lottery.copy(ownerId = "")

        assertTrue(buildLotteryResultNotifications(noOwner, listOf(winner), listOf(winner)).isEmpty())
    }
}