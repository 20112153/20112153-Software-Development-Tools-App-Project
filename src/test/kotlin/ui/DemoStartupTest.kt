package ui

import org.junit.jupiter.api.io.TempDir
import persistence.GymFileStore
import service.DemoData
import service.GymService
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DemoStartupTest {
    @TempDir lateinit var directory: Path

    private fun run(path: Path, gym: GymService, vararg answers: String): String {
        val input = answers.iterator()
        val lines = mutableListOf<String>()
        GymConsole(gym, { if (input.hasNext()) input.next() else null }, lines::add, path).run()
        return lines.joinToString("\n")
    }

    @Test
    fun `invalid first choice retries then demo can be viewed and saved`() {
        val path = directory.resolve("demo.json")
        val gym = GymService()
        val output = run(path, gym, "bad", "1", "6", "1", "rowan", "3", "4", "5", "0", "0")
        assertTrue(output.contains("Invalid option. Please choose 1, 2 or 0."))
        assertTrue(output.contains("Demonstration data loaded: 8 members, 5 classes, 15 bookings."))
        assertTrue(output.contains("#1: Alex Rowan"))
        assertTrue(output.contains("#3: Cara Rowan"))
        assertTrue(output.contains("#1: Yoga - 4/4 booked, 0 free"))
        assertTrue(output.contains("#5: Strength Training - 0/6 booked, 6 free"))
        assertTrue(output.contains("#8: Holly Byrne - 0 bookings"))
        val loaded = GymService()
        GymFileStore().load(path, loaded)
        assertEquals(DemoData.snapshot(), gym.snapshot())
        assertEquals(gym.snapshot(), loaded.snapshot())
    }

    @Test
    fun `demo edits persist and restart does not reseed them`() {
        val path = directory.resolve("demo.json")
        val first = GymService()
        run(path, first, "1", "1", "3", "8", "Changed Name", "0", "3", "4", "1", "4", "5", "0", "0")
        val second = GymService()
        val output = run(path, second, "0")
        assertTrue(output.contains("Saved data loaded."))
        assertFalse(output.contains("Choose how to start"))
        assertEquals(first.snapshot(), second.snapshot())
        assertEquals("Changed Name", second.listMembers().last().name)
        assertEquals(1, second.bookingsForClass(5).size)
    }

    @Test
    fun `empty choice starts empty and a saved empty dataset is not reseeded`() {
        val path = directory.resolve("empty.json")
        val first = GymService()
        val output = run(path, first, "2", "0")
        assertFalse(output.contains("Demonstration data loaded"))
        assertEquals(GymService().snapshot(), first.snapshot())
        assertTrue(Files.exists(path))
        val next = GymService()
        assertFalse(run(path, next, "0").contains("Choose how to start"))
        assertEquals(first.snapshot(), next.snapshot())
    }

    @Test
    fun `cancel and EOF before a selection create no data file`() {
        val cancelled = directory.resolve("cancel.json")
        val eof = directory.resolve("eof.json")
        run(cancelled, GymService(), "0")
        run(eof, GymService(), "invalid")
        assertFalse(Files.exists(cancelled))
        assertFalse(Files.exists(eof))
    }

    @Test
    fun `existing user data always takes precedence over sample data`() {
        val path = directory.resolve("existing.json")
        val original = GymService().apply { addMember("Existing Member") }
        GymFileStore().save(path, original)
        val loaded = GymService()
        val output = run(path, loaded, "0")
        assertFalse(output.contains("Choose how to start"))
        assertEquals(original.snapshot(), loaded.snapshot())
    }

    @Test
    fun `invalid existing data is not replaced by samples`() {
        val path = directory.resolve("corrupt.json")
        Files.writeString(path, "{broken")
        val output = run(path, GymService(), "1", "0")
        assertTrue(output.contains("Could not load saved data"))
        assertFalse(output.contains("Choose how to start"))
        assertEquals("{broken", Files.readString(path))
    }
}
