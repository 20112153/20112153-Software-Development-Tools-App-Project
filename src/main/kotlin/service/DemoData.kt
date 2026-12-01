package service

import model.Booking
import model.ClassSession
import model.Member

/** Fictional, repeatable example data. GymService.restore validates it before use. */
object DemoData {
    fun snapshot(): GymSnapshot = GymSnapshot(
        members = listOf(
            Member(1, "Alex Rowan"),
            Member(2, "Ben Doyle"),
            Member(3, "Cara Rowan"),
            Member(4, "Daniel Reed"),
            Member(5, "Eva Walsh"),
            Member(6, "Finn Clarke"),
            Member(7, "Grace Nolan"),
            Member(8, "Holly Byrne")
        ),
        classes = listOf(
            ClassSession(1, "Yoga", 4),
            ClassSession(2, "Spin", 6),
            ClassSession(3, "Boxing", 5),
            ClassSession(4, "Pilates", 5),
            ClassSession(5, "Strength Training", 6)
        ),
        bookings = listOf(
            Booking(1, 1), Booking(2, 1), Booking(3, 1), Booking(4, 1),
            Booking(1, 2), Booking(2, 2), Booking(5, 2), Booking(6, 2), Booking(7, 2),
            Booking(2, 3), Booking(3, 3), Booking(5, 3),
            Booking(1, 4), Booking(4, 4), Booking(6, 4)
        ),
        nextMemberId = 9,
        nextClassId = 6
    )
}
