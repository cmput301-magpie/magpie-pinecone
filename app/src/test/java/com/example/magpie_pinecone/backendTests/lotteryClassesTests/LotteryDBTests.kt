package com.example.magpie_pinecone.backendTests.lotteryClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import com.example.magpie_pinecone.backend.lotteryClasses.pickLotteryForCampsite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.example.magpie_pinecone.backend.lotteryClasses.isReadyToDrawWinners
import com.example.magpie_pinecone.backend.lotteryClasses.pickLotteryForCampsite
import com.example.magpie_pinecone.backend.lotteryClasses.selectLotteryWinners
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class LotteryDBTests {

    private val now = Date(1_800_000_000_000)   // a fixed "now" so the test always gives the same result
    private fun daysFromNow(days: Long) = Date(now.time + days * 86_400_000L)

    private fun testLottery (
        id: String,
        campsiteID: String,
        registrationStart: Date? = null,
        registrationEnd: Date? = null
    ) = Lottery(
        id = id,
        campsites = mutableListOf(Campsite(ID = campsiteID)),
        registrationStartDate = registrationStart,
        registrationEndDate = registrationEnd
    )

    @Test
    fun pickLottery_choosesLotteryThatIncludesTheCampsite() {
        val other = testLottery("other", "site2")
        val wanted = testLottery("wanted", "site1")

        // The other lottery comes first, but it is for a different campsite
        assertEquals("wanted", pickLotteryForCampsite(listOf(other, wanted), "site1", now)?.id)
    }

    @Test
    fun pickLottery_withNoLotteryForCampsite_returnsNull() {
        val lotteries = listOf(testLottery("a", "site2"), testLottery("b", "site3"))

        assertNull(pickLotteryForCampsite(lotteries, "site1", now))
        assertNull(pickLotteryForCampsite(emptyList(), "site1", now))
    }

    @Test
    fun pickLottery_prefersTheOneWithOpenRegistration() {
        val old = testLottery("old", "site1", daysFromNow(-20), daysFromNow(-10))
        val future = testLottery("future", "site1", daysFromNow(10), daysFromNow(20))
        val open = testLottery("open", "site1", daysFromNow(-1), daysFromNow(5))

        assertEquals("open", pickLotteryForCampsite(listOf(old, future, open), "site1", now)?.id)
    }

    // ---------- When winners can be drawn (US 02.05.01) ----------

    @Test
    fun readyToDraw_afterRegistrationEnds_isTrue() {
        val lottery = Lottery(id = "lottery123", registrationEndDate = daysFromNow(-1))

        assertTrue(isReadyToDrawWinners(lottery, now))
    }

    @Test
    fun readyToDraw_atRegistrationEnd_isTrue() {
        // Registration is over the moment "now" reaches the end date
        val lottery = Lottery(id = "lottery123", registrationEndDate = now)

        assertTrue(isReadyToDrawWinners(lottery, now))
    }

    @Test
    fun readyToDraw_beforeRegistrationEnds_isFalse() {
        val lottery = Lottery(id = "lottery123", registrationEndDate = daysFromNow(1))

        assertFalse(isReadyToDrawWinners(lottery, now))
    }

    @Test
    fun readyToDraw_noEndDate_isFalse() {
        assertFalse(isReadyToDrawWinners(Lottery(id = "lottery123"), now))
    }

    @Test
    fun readyToDraw_badId_isFalse() {
        // A blank ID or one with "/" can't be used as a Firestore document
        val blank = Lottery(id = "", registrationEndDate = daysFromNow(-1))
        val slash = Lottery(id = "abc/123", registrationEndDate = daysFromNow(-1))

        assertFalse(isReadyToDrawWinners(blank, now))
        assertFalse(isReadyToDrawWinners(slash, now))
    }

    @Test
    fun readyToDraw_alreadyHasWinners_isFalse() {
        // A lottery is only drawn once
        val lottery = Lottery(
            id = "lottery123",
            registrationEndDate = daysFromNow(-1),
            winners = listOf(Entrant(id = "abc123"))
        )

        assertFalse(isReadyToDrawWinners(lottery, now))
    }

    // ---------- Picking winners (US 02.04.05, US 02.05.01) ----------

    // Five sample entrants on a waitlist
    private val entrants = listOf(
        Entrant(id = "abc123", name = "Baby Gronk"),
        Entrant(id = "def456"),
        Entrant(id = "ghi789"),
        Entrant(id = "jkl012"),
        Entrant(id = "mno345")
    )

    @Test
    fun selectWinners_picksCorrectNumber() {
        assertEquals(2, selectLotteryWinners(entrants, 2).size)
    }

    @Test
    fun selectWinners_fewerEntrantsThanWinners_picksEveryone() {
        // Never more winners than people on the waitlist
        assertEquals(5, selectLotteryWinners(entrants, 10).size)
    }

    @Test
    fun selectWinners_zeroOrNegative_picksNobody() {
        assertTrue(selectLotteryWinners(entrants, 0).isEmpty())
        assertTrue(selectLotteryWinners(entrants, -1).isEmpty())
    }

    @Test
    fun selectWinners_emptyWaitlist_picksNobody() {
        assertTrue(selectLotteryWinners(emptyList(), 3).isEmpty())
    }

    @Test
    fun selectWinners_comeFromWaitlistWithNoDuplicates() {
        val winners = selectLotteryWinners(entrants, 3)
        val ids = winners.map { it.id }

        // Every winner was on the waitlist, and nobody is picked twice
        assertTrue(entrants.map { it.id }.containsAll(ids))
        assertEquals(ids.size, ids.toSet().size)
    }


    @Test
    fun pickLottery_withNoOpenRegistration_fallsBackToFirstMatch() {
        val old = testLottery("old", "site1", daysFromNow(-20), daysFromNow(-10))
        val future = testLottery("future", "site1", daysFromNow(10), daysFromNow(20))

        assertEquals("old", pickLotteryForCampsite(listOf(old, future), "site1", now)?.id)
    }
}