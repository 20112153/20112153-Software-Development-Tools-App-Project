@echo off
setlocal
pushd "%~dp0"
if errorlevel 1 (
    echo Unable to open the project directory.
    pause
    exit /b 1
)
call gradlew.bat --console=plain -q run
set "RESULT=%ERRORLEVEL%"
popd
if not "%RESULT%"=="0" (
    echo Application launch failed. Check that JDK 21 is installed and configured.
    pause
)
exit /b %RESULT%
