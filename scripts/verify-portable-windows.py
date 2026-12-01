"""Verify the extracted Windows package with no usable host Java configuration."""
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
ARCHIVE = ROOT / "build/portable/gym-class-manager-windows-x64.zip"


def main():
    with tempfile.TemporaryDirectory(prefix="portable app test ") as directory:
        root = Path(directory)
        with zipfile.ZipFile(ARCHIVE) as archive:
            archive.extractall(root)
        app = root / "Gym-Class-Manager"
        windows = Path(os.environ["SystemRoot"])
        env = os.environ.copy()
        env.update({
            "JAVA_HOME": str(root / "nonexistent Java 8"),
            "PATH": str(windows / "System32") + os.pathsep + str(windows),
            "JAVA_TOOL_OPTIONS": "-intentionally-invalid-option",
            "JDK_JAVA_OPTIONS": "-intentionally-invalid-option",
            "_JAVA_OPTIONS": "-intentionally-invalid-option",
            "CLASSPATH": str(root / "nonexistent")
        })
        def launch(answers):
            result = subprocess.run(
                [str(windows / "System32/cmd.exe"), "/d", "/c", "start-app.bat"],
                cwd=app, env=env, input="\n".join(answers) + "\n",
                stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                text=True, timeout=60
            )
            if result.returncode:
                raise AssertionError(result.stdout)
            return result.stdout

        output = launch(["1", "6", "4", "0", "1", "1", "Portable User", "0", "0"])
        for expected in ["Demonstration data loaded: 8 members, 5 classes, 15 bookings.",
                         "Gym Class Manager / Home", "8 members | 5 classes | 15 bookings", "0. Back to Home",
                         "#1: Yoga - 4/4 booked, 0 free", "Member #9 added.", "Data saved."]:
            assert expected in output, output
        save = app / "data/gym-data.json"
        state = json.loads(save.read_text(encoding="utf-8"))
        assert len(state["members"]) == 9
        assert state["members"][-1] == {"id": 9, "name": "Portable User"}
        assert len(state["bookings"]) == 15
        output = launch(["1", "2", "0", "0"])
        assert "Saved data loaded." in output and "Portable User" in output, output
        assert "Choose how to start" not in output, output
        assert json.loads(save.read_text(encoding="utf-8")) == state
        save.rename(app / "data/backup.json")
        output = launch(["2", "0"])
        assert "Choose how to start" in output and "Data saved." in output, output
        assert json.loads(save.read_text(encoding="utf-8"))["members"] == []
        assert json.loads((app / "data/backup.json").read_text(encoding="utf-8")) == state
        print("PASS: extracted portable Windows app, invalid host Java, demo data, restart and empty mode.")


if __name__ == "__main__":
    main()
