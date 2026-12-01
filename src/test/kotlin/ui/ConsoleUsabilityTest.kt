package ui

import service.DemoData
import service.GymService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConsoleUsabilityTest {
    private fun demo() = GymService().apply { restore(DemoData.snapshot()) }

    private fun play(gym: GymService, vararg answers: String): String {
        val replies = answers.iterator()
        val lines = mutableListOf<String>()
        GymConsole(gym, { prompt ->
            lines.add(prompt)
            if (replies.hasNext()) replies.next() else null
        }, lines::add).run()
        return lines.joinToString("\n")
    }

    @Test
    fun `home and booking selections display useful context before asking for IDs`() {
        val gym = demo()
        val text = play(gym, "3", "1", "1", "5", "2", "0", "0")
        assertTrue(text.contains("8 members | 5 classes | 15 bookings"))
        assertTrue(text.indexOf("#1: Alex Rowan (3 bookings)") < text.indexOf("Member ID:"))
        assertTrue(text.contains("Booking for Alex Rowan (#1)"))
        assertTrue(text.indexOf("#1: Yoga (4/4 booked) | FULL | Already booked") in 0 until text.indexOf("Class ID:"))
        assertTrue(text.contains("#5: Strength Training (0/6 booked) | 6 free"))
        assertTrue(text.contains("Member #1 -> Class #5 (Strength Training) | Alex Rowan"))
        assertTrue(text.contains("8 members | 5 classes | 16 bookings"))
        assertEquals(16, gym.snapshot().bookings.size)
    }

    @Test
    fun `moving and cancelling show only the selected members current bookings`() {
        val gym = demo()
        val text = play(gym, "3", "4", "1", "4", "5", "3", "1", "5", "0", "0")
        assertTrue(text.contains("Current bookings for Alex Rowan (#1):"))
        assertTrue(text.indexOf("Member #1 -> Class #4 (Pilates) | Alex Rowan") in 0 until text.indexOf("Current class ID:"))
        assertTrue(text.contains("Move to which class?"))
        assertTrue(text.contains("Booking moved to the new class."))
        assertTrue(text.contains("Booking cancelled."))
        assertEquals(2, gym.bookingsForMember(1).size)
    }

    @Test
    fun `back cancels pending edits and search without changing records`() {
        val gym = demo()
        val original = gym.snapshot()
        val text = play(gym,
            "1", "1", ":BACK", "3", "1", ":back", "4", ":back", "0",
            "2", "1", "New class", ":back", "3", "1", "New name", ":back", "0",
            "3", "1", "1", ":back", "4", "1", "4", ":back", "3", "1", ":back", "0",
            "6", "1", ":back", "2", ":back", "5", "0", "0"
        )
        assertEquals(original, gym.snapshot())
        assertEquals(10, Regex("Action cancelled\\.").findAll(text).count())
        assertTrue(text.contains("#8: Holly Byrne - 0 bookings"))
        assertTrue(text.contains("0. Back to Home"))
    }

    @Test
    fun `deletion shows the affected name and booking count and handles unknown classes`() {
        val gym = demo()
        val original = gym.snapshot()
        val text = play(gym,
            "1", "4", "1", "n", "0",
            "2", "4", "1", "n", "3", "999", "Unknown", "5", "4", "999", "y", "0", "0"
        )
        assertTrue(text.contains("Delete Alex Rowan (#1) and 3 associated booking(s)?"))
        assertTrue(text.contains("Delete Yoga (#1) and 4 associated booking(s)?"))
        assertTrue(text.contains("New name for class #999"))
        assertTrue(text.contains("Class not found."))
        assertEquals(original, gym.snapshot())
    }
}
