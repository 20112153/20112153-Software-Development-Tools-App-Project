"""Build a Windows x64 portable ZIP using the CI JDK and tested Gradle distribution."""
import os
from pathlib import Path
import shutil
import subprocess
import zipfile
import hashlib

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build" / "portable"
APP = OUT / "Gym-Class-Manager"
ARCHIVE = OUT / "gym-class-manager-windows-x64.zip"


def main():
    if os.name != "nt":
        raise RuntimeError("The Windows portable distribution must be built on Windows.")
    jdk = Path(os.environ["JAVA_HOME"])
    if OUT.exists():
        shutil.rmtree(OUT)
    APP.mkdir(parents=True)
    shutil.copytree(ROOT / "build/install/gym-class-manager/lib", APP / "lib")
    subprocess.run([
        str(jdk / "bin/jlink.exe"),
        "--module-path", str(jdk / "jmods"),
        "--add-modules", "java.se,jdk.unsupported,jdk.crypto.ec",
        "--strip-debug", "--no-header-files", "--no-man-pages",
        "--output", str(APP / "runtime")
    ], check=True)
    shutil.copy2(ROOT / "scripts/portable-start-app.bat", APP / "start-app.bat")
    (APP / "README.txt").write_text(
        "Gym Class Manager - portable Windows x64 edition\n\n"
        "Extract the entire ZIP into a writable folder and double-click start-app.bat.\n"
        "No Java installation, Gradle, administrator access or internet is required to run.\n"
        "On first launch choose 1 for demonstration data or 2 to start empty.\n"
        "Data is stored next to the launcher in data/gym-data.json.\n"
        "Keep a backup of that file when moving or updating the application.\n"
        "The bundled Java runtime is supplied with its license notices in runtime/legal.\n",
        encoding="utf-8"
    )
    with zipfile.ZipFile(ARCHIVE, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for path in sorted(APP.rglob("*")):
            if path.is_file():
                z.write(path, path.relative_to(OUT))
    with zipfile.ZipFile(ARCHIVE) as z:
        bad = z.testzip()
        if bad:
            raise RuntimeError("Corrupt ZIP entry: " + bad)
    digest = hashlib.sha256(ARCHIVE.read_bytes()).hexdigest()
    (OUT / "SHA256SUMS.txt").write_text(f"{digest}  {ARCHIVE.name}\n", encoding="ascii")
    commit = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    (OUT / "SOURCE_COMMIT.txt").write_text(commit + "\n", encoding="ascii")
    print(f"Portable archive created: {ARCHIVE.name}, {ARCHIVE.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
