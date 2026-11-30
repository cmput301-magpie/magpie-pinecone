package com.example.magpie_pinecone.backendTests.lotteryClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import com.example.magpie_pinecone.backend.lotteryClasses.isWaitlistFull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import com.example.magpie_pinecone.backend.lotteryClasses.confirmedCampsites
import com.example.magpie_pinecone.backend.lotteryClasses.isBookingOpen
import com.example.magpie_pinecone.backend.lotteryClasses.isRegistrationOpen

class LotteryTests {

    @Test
    fun baseConstructors() {
        val lottery = Lottery()   // Firestore needs every class object to have base constructors

        assertEquals("", lottery.id)
        assertEquals("", lottery.ownerId)
        assertTrue(lottery.campsites.isEmpty())
        assertEquals(null, lottery.activeStartDate)
        assertEquals(null, lottery.activeEndDate)
        assertEquals(null, lottery.registrationStartDate)
        assertEquals(null, lottery.registrationEndDate)
        assertEquals(null, lottery.bookingStartDate)
        assertEquals(null, lottery.bookingEndDate)
        assertEquals(1, lottery.numberOfWinners)
        assertNull(lottery.waitlistCapacity)
        assertTrue(lottery.waitlist.isEmpty())
        assertTrue(lottery.winners.isEmpty())
        assertTrue(lottery.acceptedOwnerIds.isEmpty())
        assertTrue(lottery.declinedEntrantIds.isEmpty())
    }


    @Test
    fun valuedConstructors() {
        val campsite = Campsite()
        val entrant1 = Entrant()
        val entrant2 = Entrant()

        val activeStart = Date()
        val activeEnd = Date()
        val registrationStart = Date()
        val registrationEnd = Date()
        val bookingStart = Date()
        val bookingEnd = Date()

        val lottery = Lottery(
            id = "lottery123",
            ownerId = "owner123",
            campsites = mutableListOf(campsite),
            activeStartDate = activeStart,
            activeEndDate = activeEnd,
            registrationStartDate = registrationStart,
            registrationEndDate = registrationEnd,
            bookingStartDate = bookingStart,
            bookingEndDate = bookingEnd,
            numberOfWinners = 2,
            waitlistCapacity = 50,
            waitlist = mutableListOf(entrant1, entrant2),
            winners = listOf(entrant1)
        )

        assertEquals("lottery123", lottery.id)
        assertEquals("owner123", lottery.ownerId)

        assertEquals(mutableListOf(campsite), lottery.campsites)

        assertEquals(activeStart, lottery.activeStartDate)
        assertEquals(activeEnd, lottery.activeEndDate)
        assertEquals(registrationStart, lottery.registrationStartDate)
        assertEquals(registrationEnd, lottery.registrationEndDate)
        assertEquals(bookingStart, lottery.bookingStartDate)
        assertEquals(bookingEnd, lottery.bookingEndDate)

        assertEquals(2, lottery.numberOfWinners)
        assertEquals(50, lottery.waitlistCapacity)

        assertEquals(mutableListOf(entrant1, entrant2), lottery.waitlist)
        assertEquals(listOf(entrant1), lottery.winners)
    }

    @Test
    fun twoLotteries_doNotShareLists() {
        val a = Lottery()
        val b = Lottery()

        // Changing lists of a to see if b lists also update
        a.campsites.add(Campsite())
        a.waitlist.add(Entrant())

        assertTrue(b.campsites.isEmpty())
        assertTrue(b.waitlist.isEmpty())
    }

    @Test
    fun generateWinners_picksCorrectNumber() {
        val lottery = Lottery(
            numberOfWinners = 2,
            waitlist = mutableListOf(Entrant(id = "E1"), Entrant(id = "E2"), Entrant(id = "E3"))
        )

        val winners = lottery.generateWinners()

        // Only 2 winners should be picked out of 3 entrants
        assertEquals(2, winners.size)
    }

    @Test
    fun generateWinners_waitlistSmallerThanWinners() {
        val lottery = Lottery(
            numberOfWinners = 5,
            waitlist = mutableListOf(Entrant(id = "E1"), Entrant(id = "E2"))
        )

        val winners = lottery.generateWinners()

        // Only 2 people joined, so everyone wins (no crash, no extra winners)
        assertEquals(2, winners.size)
    }

    @Test
    fun generateWinners_emptyWaitlist() {
        val lottery = Lottery(numberOfWinners = 3)

        val winners = lottery.generateWinners()

        // Nobody joined, so there are no winners
        assertTrue(winners.isEmpty())
        assertTrue(lottery.winners.isEmpty())
    }

    @Test
    fun generateWinners_winnersComeFromWaitlist() {
        val e1 = Entrant(id = "E1")
        val e2 = Entrant(id = "E2")
        val e3 = Entrant(id = "E3")
        val lottery = Lottery(numberOfWinners = 2, waitlist = mutableListOf(e1, e2, e3))

        val winners = lottery.generateWinners()

        // Every winner must be someone who was on the waitlist
        for (winner in winners) {
            assertTrue(lottery.waitlist.contains(winner))
        }
    }

    @Test
    fun generateWinners_noDuplicateWinners() {
        val lottery = Lottery(
            numberOfWinners = 3,
            waitlist = mutableListOf(Entrant(id = "E1"), Entrant(id = "E2"), Entrant(id = "E3"))
        )

        val winners = lottery.generateWinners()

        // A set removes duplicates, so the sizes match only if nobody won twice
        assertEquals(winners.size, winners.toSet().size)
    }

    @Test
    fun generateWinners_updatesWinnersProperty() {
        val lottery = Lottery(
            numberOfWinners = 1,
            waitlist = mutableListOf(Entrant(id = "E1"), Entrant(id = "E2"))
        )

        val returned = lottery.generateWinners()

        // The returned list should also be saved on the lottery
        assertEquals(returned, lottery.winners)
    }

    @Test
    fun generateWinners_doesNotChangeWaitlist() {
        val e1 = Entrant(id = "E1")
        val e2 = Entrant(id = "E2")
        val e3 = Entrant(id = "E3")
        val lottery = Lottery(numberOfWinners = 2, waitlist = mutableListOf(e1, e2, e3))

        lottery.generateWinners()

        // The waitlist should stay the same (same people, same order)
        assertEquals(mutableListOf(e1, e2, e3), lottery.waitlist)
    }

    @Test
    fun waitlist_withNoCapacity_isNeverFull() {
        assertFalse(isWaitlistFull(count = 0, capacity = null))
        assertFalse(isWaitlistFull(count = 100_000, capacity = null))
    }

    @Test
    fun waitlist_belowCapacity_isNotFull() {
        assertFalse(isWaitlistFull(count = 0, capacity = 3))
        assertFalse(isWaitlistFull(count = 2, capacity = 3))
    }

    @Test
    fun waitlist_atCapacity_isFull() {
        assertTrue(isWaitlistFull(count = 3, capacity = 3))
    }

    @Test
    fun waitlist_overCapacity_isFull() {
        // Happens if the owner lowers the capacity below the current number of entrants when editing lottery
        assertTrue(isWaitlistFull(count = 5, capacity = 3))
    }

    // ---------- Registration period (US 02.04.03) ----------

    private val now = Date(1_800_000_000_000)   // a fixed "now" so the tests always give the same result
    private fun daysFromNow(days: Long) = Date(now.time + days * 86_400_000L)

    @Test
    fun registration_duringPeriod_isOpen() {
        val lottery = Lottery(registrationStartDate = daysFromNow(-1), registrationEndDate = daysFromNow(1))

        assertTrue(isRegistrationOpen(lottery, now))
    }

    @Test
    fun registration_beforeStart_isClosed() {
        val lottery = Lottery(registrationStartDate = daysFromNow(1), registrationEndDate = daysFromNow(5))

        assertFalse(isRegistrationOpen(lottery, now))
    }

    @Test
    fun registration_atEnd_isClosed() {
        // Same rule as the winner draw: registration is over once "now" reaches the end date
        val lottery = Lottery(registrationStartDate = daysFromNow(-5), registrationEndDate = now)

        assertFalse(isRegistrationOpen(lottery, now))
    }

    @Test
    fun registration_noEndDate_isClosed() {
        // Winners can never be drawn without an end date, so nobody should join
        val lottery = Lottery(registrationStartDate = daysFromNow(-1))

        assertFalse(isRegistrationOpen(lottery, now))
    }

    @Test
    fun registration_noStartDate_isOpenUntilEnd() {
        val lottery = Lottery(registrationEndDate = daysFromNow(1))

        assertTrue(isRegistrationOpen(lottery, now))
    }

    // ---------- Booking period (US 02.04.04) ----------

    @Test
    fun booking_duringPeriod_isOpen() {
        val lottery = Lottery(bookingStartDate = daysFromNow(-1), bookingEndDate = daysFromNow(1))

        assertTrue(isBookingOpen(lottery, now))
    }

    @Test
    fun booking_beforeStart_isClosed() {
        val lottery = Lottery(bookingStartDate = daysFromNow(1), bookingEndDate = daysFromNow(5))

        assertFalse(isBookingOpen(lottery, now))
    }

    @Test
    fun booking_onLastDay_isStillOpen() {
        // The booking end day counts as a full day, so later that same day is still open
        val lottery = Lottery(bookingStartDate = daysFromNow(-5), bookingEndDate = now)
        val laterThatDay = Date(now.time + 60 * 60 * 1000L)   // 1 hour later

        assertTrue(isBookingOpen(lottery, laterThatDay))
    }

    @Test
    fun booking_dayAfterEnd_isClosed() {
        val lottery = Lottery(bookingStartDate = daysFromNow(-5), bookingEndDate = daysFromNow(-2))

        assertFalse(isBookingOpen(lottery, now))
    }

    @Test
    fun booking_noDates_isOpen() {
        // Older lotteries without booking dates have no limit
        assertTrue(isBookingOpen(Lottery(), now))
    }

    // ---------- Shared lotteries (US 02.04.08) ----------

    @Test
    fun confirmedCampsites_onlyKeepsAgreedOwners() {
        val lottery = Lottery(
            ownerId = "abc123",
            campsites = mutableListOf(
                Campsite(ID = "mine", ownerId = "abc123"),       // the creator's own campsite
                Campsite(ID = "accepted", ownerId = "def456"),   // partner who accepted
                Campsite(ID = "pending", ownerId = "ghi789"),    // partner who hasn't answered
                Campsite(ID = "old", ownerId = "")               // older data with no owner saved
            ),
            acceptedOwnerIds = mutableListOf("def456")
        )

        val ids = confirmedCampsites(lottery).map { it.ID }

        assertEquals(listOf("mine", "accepted", "old"), ids)
    }

    @Test
    fun confirmedCampsites_noPartners_keepsAll() {
        val lottery = Lottery(
            ownerId = "abc123",
            campsites = mutableListOf(
                Campsite(ID = "site1", ownerId = "abc123"),
                Campsite(ID = "site2", ownerId = "abc123")
            )
        )

        assertEquals(2, confirmedCampsites(lottery).size)
    }

}