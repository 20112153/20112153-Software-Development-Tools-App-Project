package ui

import service.BookingResult
import service.DemoData
import service.GymService
import service.RescheduleResult
import persistence.GymFileStore
import java.nio.file.Files
import java.nio.file.Path
import utils.readText

/**
 * Simple console menus. All booking rules and data changes are handled by GymService.
 * Input and output can be replaced in tests without reading from the real console.
 */
class GymConsole(
    private val gym: GymService = GymService(),
    private val input: (String) -> String? = ::readText,
    private val output: (String) -> Unit = ::println,
    private val dataFile: Path? = null
) {
    private val storage = GymFileStore()
    private var autoSaveEnabled = true

    fun run() {
        output("Gym Class Manager")
        // If the old file is corrupt, keep it untouched instead of overwriting it on exit.
        if (dataFile != null && Files.exists(dataFile)) {
            try {
                storage.load(dataFile, gym)
                output("Saved data loaded.")
            } catch (error: Exception) {
                output("Could not load saved data: ${error.message}")
                output("Data file was not changed. Fix it before starting again.")
                return
            }
        } else if (dataFile != null && !chooseInitialData()) {
            return
        }
        try {
        while (true) {
            val state = gym.snapshot()
            menu(
                "Home",
                "${state.members.size} members | ${state.classes.size} classes | ${state.bookings.size} bookings",
                "1. Manage members",
                "2. Manage classes",
                "3. Manage bookings",
                "4. Save changes now",
                "5. Reload last save (discard unsaved changes)",
                "6. Search / Reports",
                "0. Save and exit"
            )
            when (ask("Select: ") ?: return) {
                "1" -> membersMenu()
                "2" -> classesMenu()
                "3" -> bookingsMenu()
                "4" -> saveData()
                "5" -> loadData()
                "6" -> searchReportsMenu()
                "0" -> {
                    output("Goodbye!")
                    return
                }
                else -> output("Invalid option. Please try again.")
            }
        }
        } finally {
            if (dataFile != null && autoSaveEnabled) saveData()
        }
    }

    /** Only offered when no saved file exists; cancelling does not create a file. */
    private fun chooseInitialData(): Boolean {
        output("Welcome! Choose how to start:")
        output("1. Start with demonstration data")
        output("2. Start with an empty application")
        output("0. Exit")
        while (true) {
            when (ask("Select: ")) {
                "1" -> {
                    gym.restore(DemoData.snapshot())
                    output("Demonstration data loaded: 8 members, 5 classes, 15 bookings.")
                    return true
                }
                "2" -> return true
                "0", null -> return false
                else -> output("Invalid option. Please choose 1, 2 or 0.")
            }
        }
    }

    private fun saveData() {
        val path = dataFile
        if (path == null) {
            output("Storage is not configured.")
            return
        }
        try {
            storage.save(path, gym)
            autoSaveEnabled = true
            output("Data saved.")
        } catch (error: Exception) {
            output("Could not save data: ${error.message}")
        }
    }

    private fun loadData() {
        val path = dataFile
        if (path == null) {
            output("Storage is not configured.")
            return
        }
        try {
            storage.load(path, gym)
            output("Data loaded.")
        } catch (error: Exception) {
            output("Could not load data: ${error.message}")
            if (Files.exists(path)) {
                autoSaveEnabled = false
                output("Autosave disabled to protect the existing file. Use Save to overwrite it explicitly.")
            }
        }
    }

    private fun searchReportsMenu() {
        while (true) {
            menu("Search / Reports",
                "1. Find members by name",
                "2. Find classes by name",
                "3. Classes with available spaces",
                "4. Class booking totals (occupancy)",
                "5. Member booking counts",
                "0. Back to Home"
            )
            when (ask("Select: ") ?: return) {
                "1" -> {
                    val term = askField("Member name contains: ") ?: continue
                    safely {
                        val results = gym.searchMembers(term)
                        if (results.isEmpty()) output("No matching members.")
                        else results.forEach { output("#${it.id}: ${it.name}") }
                    }
                }
                "2" -> {
                    val term = askField("Class name contains: ") ?: continue
                    safely {
                        val results = gym.searchClasses(term)
                        if (results.isEmpty()) output("No matching classes.")
                        else results.forEach { output("#${it.id}: ${it.name}") }
                    }
                }
                "3" -> {
                    val available = gym.classesWithSpace()
                    if (available.isEmpty()) output("No classes with available spaces.")
                    else available.forEach { output("#${it.classId}: ${it.name} (${it.remaining} free)") }
                }
                "4" -> {
                    val report = gym.classBookingSummary()
                    if (report.isEmpty()) output("No classes found.")
                    else report.forEach {
                        output("#${it.classId}: ${it.name} - ${it.booked}/${it.capacity} booked, ${it.remaining} free")
                    }
                }
                "5" -> {
                    val report = gym.memberBookingCounts()
                    if (report.isEmpty()) output("No members found.")
                    else report.forEach { output("#${it.memberId}: ${it.name} - ${it.count} bookings") }
                }
                "0" -> return
                else -> output("Invalid option. Please try again.")
            }
        }
    }

    private fun membersMenu() {
        while (true) {
            menu("Members:",
                "1. Add a member",
                "2. View all members",
                "3. Edit member name",
                "4. Delete a member",
                "0. Back to Home"
            )
            when (ask("Select: ") ?: return) {
                "1" -> addMember()
                "2" -> listMembers()
                "3" -> updateMember()
                "4" -> deleteMember()
                "0" -> return
                else -> output("Invalid option. Please try again.")
            }
        }
    }

    private fun classesMenu() {
        while (true) {
            menu("Classes:",
                "1. Add a class",
                "2. View all classes and spaces",
                "3. Edit class name and capacity",
                "4. Delete a class",
                "0. Back to Home"
            )
            when (ask("Select: ") ?: return) {
                "1" -> addClass()
                "2" -> listClasses()
                "3" -> updateClass()
                "4" -> deleteClass()
                "0" -> return
                else -> output("Invalid option. Please try again.")
            }
        }
    }

    private fun bookingsMenu() {
        while (true) {
            menu("Bookings:",
                "1. Book a member into a class",
                "2. View all bookings",
                "3. Cancel a booking",
                "4. Move a booking to another class",
                "0. Back to Home"
            )
            when (ask("Select: ") ?: return) {
                "1" -> createBooking()
                "2" -> listBookings()
                "3" -> cancelBooking()
                "4" -> moveBooking()
                "0" -> return
                else -> output("Invalid option. Please try again.")
            }
        }
    }

    private fun addMember() {
        val name = askField("Member name: ") ?: return
        safely {
            val member = gym.addMember(name)
            output("Member #${member.id} added.")
        }
    }

    private fun listMembers() {
        val members = gym.listMembers()
        if (members.isEmpty()) output("No members found.")
        else members.forEach { output("#${it.id}: ${it.name} (${gym.bookingsForMember(it.id).size} bookings)") }
    }

    private fun updateMember() {
        val id = chooseMember() ?: return
        val name = askField("New name for ${memberLabel(id)}: ") ?: return
        safely {
            if (gym.updateMember(id, name)) output("Member updated.")
            else output("Member not found.")
        }
    }

    private fun deleteMember() {
        val id = chooseMember() ?: return
        output("Delete ${memberLabel(id)} and ${gym.bookingsForMember(id).size} associated booking(s)?")
        if (askField("Confirm deletion (y/N): ")?.lowercase() != "y") {
            output("Deletion cancelled.")
            return
        }
        if (gym.deleteMember(id)) output("Member deleted.")
        else output("Member not found.")
    }

    private fun addClass() {
        val name = askField("Class name: ") ?: return
        val capacity = positiveInt("Capacity: ") ?: return
        safely {
            val session = gym.addClass(name, capacity)
            output("Class #${session.id} added.")
        }
    }

    private fun listClasses(memberId: Int? = null) {
        val classes = gym.classBookingSummary()
        val bookedByMember = gym.bookingsForMember(memberId ?: 0).map { it.classId }.toSet()
        if (classes.isEmpty()) output("No classes found.")
        else classes.forEach { session ->
            val availability = if (session.remaining == 0) "FULL" else "${session.remaining} free"
            val existing = if (session.classId in bookedByMember) " | Already booked" else ""
            output("#${session.classId}: ${session.name} (${session.booked}/${session.capacity} booked) | $availability$existing")
        }
    }

    private fun updateClass() {
        val id = chooseClass() ?: return
        val name = askField("New name for ${classLabel(id)}: ") ?: return
        val capacity = positiveInt("New capacity: ") ?: return
        safely {
            if (gym.updateClass(id, name, capacity)) output("Class updated.")
            else output("Class not found.")
        }
    }

    private fun deleteClass() {
        val id = chooseClass() ?: return
        output("Delete ${classLabel(id)} and ${gym.bookingsForClass(id).size} associated booking(s)?")
        if (askField("Confirm deletion (y/N): ")?.lowercase() != "y") {
            output("Deletion cancelled.")
            return
        }
        if (gym.deleteClass(id)) output("Class deleted.")
        else output("Class not found.")
    }

    private fun createBooking() {
        val memberId = chooseMember() ?: return
        output("Booking for ${memberLabel(memberId)}")
        val classId = chooseClass(memberId) ?: return
        when (gym.bookClass(memberId, classId)) {
            BookingResult.CREATED -> output("Booking created.")
            BookingResult.MEMBER_NOT_FOUND -> output("Member not found.")
            BookingResult.CLASS_NOT_FOUND -> output("Class not found.")
            BookingResult.ALREADY_BOOKED -> output("Member is already booked into this class.")
            BookingResult.CLASS_FULL -> output("Class is full.")
        }
    }

    private fun moveBooking() {
        val memberId = chooseMember() ?: return
        output("Current bookings for ${memberLabel(memberId)}:")
        listBookings(memberId)
        val oldClassId = positiveInt("Current class ID: ") ?: return
        output("Move to which class?")
        val newClassId = chooseClass(memberId, "New class ID: ") ?: return
        when (gym.rescheduleBooking(memberId, oldClassId, newClassId)) {
            RescheduleResult.MOVED -> output("Booking moved to the new class.")
            RescheduleResult.UNCHANGED -> output("Booking is already in that class.")
            RescheduleResult.MEMBER_NOT_FOUND -> output("Member not found.")
            RescheduleResult.BOOKING_NOT_FOUND -> output("Original booking not found.")
            RescheduleResult.CLASS_NOT_FOUND -> output("New class not found.")
            RescheduleResult.ALREADY_BOOKED -> output("Member already has a booking in the new class.")
            RescheduleResult.CLASS_FULL -> output("New class is full. Original booking kept.")
        }
    }

    private fun listBookings(memberId: Int? = null) {
        val bookings = if (memberId == null) gym.snapshot().bookings else gym.bookingsForMember(memberId)
        val memberNames = gym.listMembers().associate { it.id to it.name }
        val classNames = gym.listClasses().associate { it.id to it.name }
        if (bookings.isEmpty()) output("No bookings found.")
        else bookings.forEach { booking ->
            output("Member #${booking.memberId} -> Class #${booking.classId} (${classNames.getValue(booking.classId)}) | ${memberNames.getValue(booking.memberId)}")
        }
    }

    private fun cancelBooking() {
        val memberId = chooseMember() ?: return
        output("Current bookings for ${memberLabel(memberId)}:")
        listBookings(memberId)
        val classId = positiveInt("Class ID to cancel: ") ?: return
        if (gym.cancelBooking(memberId, classId)) output("Booking cancelled.")
        else output("Booking not found.")
    }

    private fun menu(title: String, vararg options: String) {
        output("")
        output("========================================")
        output("Gym Class Manager / $title")
        output("----------------------------------------")
        options.forEach(output)
        output("========================================")
    }

    private fun memberLabel(id: Int): String =
        gym.listMembers().find { it.id == id }?.let { "${it.name} (#$id)" } ?: "member #$id"

    private fun classLabel(id: Int): String =
        gym.listClasses().find { it.id == id }?.let { "${it.name} (#$id)" } ?: "class #$id"

    private fun chooseMember(): Int? {
        output("Members (enter the ID beside the name):")
        listMembers()
        return positiveInt("Member ID: ")
    }

    private fun chooseClass(memberId: Int? = null, prompt: String = "Class ID: "): Int? {
        output("Classes (enter the ID beside the name):")
        listClasses(memberId)
        return positiveInt(prompt)
    }

    private fun ask(prompt: String): String? = input(prompt)?.trim()

    private fun askField(prompt: String): String? {
        val answer = ask("${prompt.trimEnd()} (or :back) ")
        if (answer.equals(":back", ignoreCase = true)) {
            output("Action cancelled.")
            return null
        }
        return answer
    }

    private fun positiveInt(prompt: String): Int? {
        val text = askField(prompt) ?: return null
        val number = text.toIntOrNull()
        if (number == null || number <= 0) {
            output("Please enter a positive whole number.")
            return null
        }
        return number
    }

    private fun safely(action: () -> Unit) {
        try {
            action()
        } catch (error: IllegalArgumentException) {
            output("Error: ${error.message}")
        }
    }
}
