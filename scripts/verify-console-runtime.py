"""Black-box checks of the real console and the documented Gradle run command."""
import json
import os
import sys
from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
LAUNCHER = ROOT / "build/install/gym-class-manager/bin/gym-class-manager"


def run(command, folder, answers):
    result = subprocess.run(
        [str(part) for part in command], cwd=folder,
        input="\n".join(answers) + "\n", text=True,
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=300
    )
    if result.returncode:
        raise AssertionError(f"Application exited {result.returncode}:\n{result.stdout}")
    return result.stdout


def expect(output, *messages):
    for message in messages:
        if message not in output:
            raise AssertionError(f"Expected {message!r} in console output:\n{output}")


def snapshot(folder):
    return json.loads((folder / "data/gym-data.json").read_text(encoding="utf-8"))


def links(state):
    return {(b["memberId"], b["classId"]) for b in state["bookings"]}


def verify_launch(command, label):
    data = ROOT / "data"
    if data.exists():
        raise AssertionError("Run from a fresh checkout: refusing to touch existing data.")
    try:
        output = run(command, ROOT, ["2", "1", "1", "Gradle Launch", "0", "0"])
        expect(output, "Member #1 added.", "Data saved.")
        if label == "Platform launcher":
            expect(output, "Preparing Gym Class Manager", "Starting Gym Class Manager")
        assert snapshot(ROOT)["members"] == [{"id": 1, "name": "Gradle Launch"}]
    finally:
        if data.is_dir():
            shutil.rmtree(data)
    print(f"PASS: {label} accepts stdin and saves the member.")


def verify_gradle_launch():
    verify_launch([ROOT / "gradlew", "--no-daemon", "-q", "run"], "Gradle launch")


def verify_easy_launcher():
    if os.name == "nt":
        command = [os.environ.get("COMSPEC", "cmd.exe"), "/d", "/c", "start-app.bat"]
    else:
        command = ["sh", ROOT / "start-app.sh"]
    verify_launch(command, "Platform launcher")


def verify_app():
    with tempfile.TemporaryDirectory(prefix="gym-console-") as directory:
        folder = Path(directory)
        output = run([LAUNCHER], folder, [
            "2", "x",
            "1", "2", "1", " ", "1", "Alice", "1", "Bob", "1", "Charlie",
            "3", "3", "Carol", "4", "3", "n", "3", "abc", "2", "0",
            "2", "2", "1", "Invalid", "0", "1", "Yoga", "1",
            "1", "Spin", "2", "1", "Pilates", "3",
            "3", "3", "Pilates Plus", "4", "4", "3", "n", "2", "0",
            "3", "2", "1", "1", "1", "1", "1", "1",
            "1", "2", "1", "1", "2", "2", "1", "1", "2",
            "4", "1", "1", "2", "4", "2", "2", "1",
            "4", "1", "1", "1", "4", "1", "1", "999",
            "4", "999", "1", "2", "4", "3", "1", "2",
            "3", "1", "2", "4", "1", "1", "2", "2", "0",
            "2", "3", "2", "Invalid capacity", "1", "2", "0",
            "6", "1", "aLi", "2", "PILATES", "3", "4", "5",
            "1", " ", "2", "nonexistent", "0",
            "4", "1", "3", "1", "Temporary", "0", "5",
            "1", "2", "0", "0"
        ])
        expect(output, "Invalid option.", "No members found.", "Member name cannot be blank.",
               "Member #3 added.", "Member updated.", "Deletion cancelled.",
               "Please enter a positive whole number.", "No classes found.", "Class #3 added.",
               "Class updated.", "No bookings found.", "Booking created.",
               "Member is already booked into this class.", "Class is full.",
               "Member already has a booking in the new class.",
               "New class is full. Original booking kept.", "Booking is already in that class.",
               "New class not found.", "Member not found.", "Original booking not found.",
               "Booking cancelled.", "Booking moved to the new class.",
               "Capacity cannot be smaller", "#1: Alice", "#3: Pilates Plus",
               "#1: Yoga (1 free)", "#2: Spin - 2/2 booked, 0 free",
               "#2: Bob - 1 bookings", "Enter a search term.", "No matching classes.",
               "Data saved.", "Data loaded.", "Goodbye!")
        first = snapshot(folder)
        assert [m["name"] for m in first["members"]] == ["Alice", "Bob", "Carol"]
        assert [(c["name"], c["capacity"]) for c in first["classes"]] == [
            ("Yoga", 1), ("Spin", 2), ("Pilates Plus", 4)]
        assert links(first) == {(1, 2), (2, 2)} and len(first["bookings"]) == 2
        print("PASS: CRUD, booking errors, move, reporting, manual save/load and exit.")

        output = run([LAUNCHER], folder, [
            "3", "2", "1", "3", "3", "3", "2", "2", "0",
            "1", "4", "1", "y", "1", "Dara", "2", "0",
            "2", "4", "3", "y", "1", "Boxing", "2", "2", "0",
            "3", "2", "0", "0"
        ])
        expect(output, "Saved data loaded.", "Member #1 -> Class #2 (Spin)",
               "Member #2 -> Class #2 (Spin)", "Booking cancelled.",
               "Member deleted.", "Class deleted.", "Member #4 added.",
               "Class #4 added.", "No bookings found.")
        second = snapshot(folder)
        assert [m["id"] for m in second["members"]] == [2, 3, 4]
        assert [c["id"] for c in second["classes"]] == [1, 2, 4]
        assert second["bookings"] == []
        assert second["nextMemberId"] == 5 and second["nextClassId"] == 5
        print("PASS: restart, deletion cascades, cancel and unique IDs.")

        save = folder / "data/gym-data.json"
        corrupt = b"{broken json"
        save.write_bytes(corrupt)
        output = run([LAUNCHER], folder, ["0"])
        expect(output, "Could not load saved data", "Data file was not changed.")
        assert save.read_bytes() == corrupt
        print("PASS: invalid startup save is preserved exactly.")

        valid = json.dumps(second)
        for malformed in (valid.replace('"members":', 'members:'),
                          "/* comment */" + valid, valid + " {}"):
            save.write_text(malformed, encoding="utf-8")
            output = run([LAUNCHER], folder, ["0"])
            expect(output, "Could not load saved data", "Data file was not changed.")
            assert save.read_text(encoding="utf-8") == malformed
        print("PASS: nonstandard JSON syntax is rejected without rewriting the file.")

    with tempfile.TemporaryDirectory(prefix="gym-save-error-") as directory:
        folder = Path(directory)
        (folder / "data").write_text("not a directory")
        output = run([LAUNCHER], folder, ["2", "0"])
        expect(output, "Could not save data:")
        assert (folder / "data").read_text() == "not a directory"
        print("PASS: unwritable save path is handled without crashing.")


def verify_demo():
    with tempfile.TemporaryDirectory(prefix="gym-demo-") as directory:
        folder = Path(directory)
        output = run([LAUNCHER], folder, [
            "invalid", "1", "6", "1", "ROWAN", "2", "ing",
            "3", "4", "5", "0", "3", "1", "8", "1", "1", "1", "1",
            "4", "8", "2", "5", "4", "1", "4", "1", "4", "1", "4", "5",
            "0", "0"
        ])
        expect(output, "Invalid option. Please choose 1, 2 or 0.",
               "Demonstration data loaded: 8 members, 5 classes, 15 bookings.",
               "#1: Alex Rowan", "#3: Cara Rowan", "#3: Boxing", "#5: Strength Training",
               "#5: Strength Training (6 free)", "#1: Yoga - 4/4 booked, 0 free",
               "#5: Strength Training - 0/6 booked, 6 free", "#8: Holly Byrne - 0 bookings",
               "Class is full.", "Member is already booked into this class.",
               "Original booking not found.", "Member already has a booking in the new class.",
               "Booking moved to the new class.", "Data saved.")
        state = snapshot(folder)
        assert len(state["members"]) == 8 and len(state["classes"]) == 5
        assert len(state["bookings"]) == 15
        assert (1, 4) not in links(state) and (1, 5) in links(state)
        output = run([LAUNCHER], folder, ["6", "4", "0", "0"])
        expect(output, "Saved data loaded.", "#5: Strength Training - 1/6 booked, 5 free")
        assert "Choose how to start" not in output
        assert snapshot(folder) == state
        print("PASS: demonstration data, searches, reports, booking rules and restart.")

    with tempfile.TemporaryDirectory(prefix="gym-demo-cancel-") as directory:
        folder = Path(directory)
        output = run([LAUNCHER], folder, ["0"])
        expect(output, "Choose how to start")
        assert not (folder / "data/gym-data.json").exists()
        print("PASS: cancelling first-run setup does not create a save.")


if __name__ == "__main__":
    if sys.argv[1:] == ["--launcher-only"]:
        verify_easy_launcher()
    else:
        verify_gradle_launch()
        verify_easy_launcher()
        verify_app()
        verify_demo()
        print("ALL REAL CONSOLE CHECKS PASSED")
