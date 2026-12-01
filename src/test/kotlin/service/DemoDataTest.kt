package service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DemoDataTest {
    private fun demo() = GymService().apply { restore(DemoData.snapshot()) }

    @Test
    fun `sample data is valid and demonstrates varied occupancy and relationships`() {
        val gym = demo()
        assertEquals(8, gym.listMembers().size)
        assertEquals(5, gym.listClasses().size)
        assertEquals(15, gym.snapshot().bookings.size)
        assertEquals(listOf(4, 5, 3, 3, 0), gym.classBookingSummary().map { it.booked })
        assertEquals(listOf(2, 3, 4, 5), gym.classesWithSpace().map { it.classId })
        assertEquals(listOf(1, 3), gym.searchMembers("  rOwAn  ").map { it.id })
        assertEquals(listOf(3, 5), gym.searchClasses("ING").map { it.id })
        assertEquals(listOf(3, 3, 2, 2, 2, 2, 1, 0), gym.memberBookingCounts().map { it.count })
        assertEquals(9, gym.addMember("New Member").id)
        assertEquals(6, gym.addClass("New Class", 2).id)
    }

    @Test
    fun `sample data exercises booking rules and normal CRUD without altering future samples`() {
        val gym = demo()
        val original = gym.snapshot()
        assertEquals(BookingResult.CLASS_FULL, gym.bookClass(8, 1))
        assertEquals(BookingResult.ALREADY_BOOKED, gym.bookClass(1, 1))
        assertEquals(RescheduleResult.CLASS_FULL, gym.rescheduleBooking(5, 3, 1))
        assertEquals(RescheduleResult.ALREADY_BOOKED, gym.rescheduleBooking(1, 4, 1))
        assertEquals(original, gym.snapshot())
        assertEquals(RescheduleResult.MOVED, gym.rescheduleBooking(1, 4, 5))
        assertEquals(BookingResult.CREATED, gym.bookClass(8, 5))
        assertTrue(gym.cancelBooking(8, 5))
        assertTrue(gym.updateMember(8, "Updated Member"))
        assertTrue(gym.updateClass(5, "Updated Class", 7))
        assertTrue(gym.deleteMember(2))
        assertTrue(gym.bookingsForMember(2).isEmpty())
        assertTrue(gym.deleteClass(1))
        assertTrue(gym.bookingsForClass(1).isEmpty())
        assertEquals(original, demo().snapshot())
    }
}
