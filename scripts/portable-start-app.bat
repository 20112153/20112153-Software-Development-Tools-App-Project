@echo off
setlocal
title Gym Class Manager
pushd "%~dp0"
if errorlevel 1 (
    echo Unable to open the application directory.
    pause
    exit /b 1
)
if not exist "runtime\bin\java.exe" goto missing
if not exist "lib\*.jar" goto missing
rem Use the bundled runtime, not the computer's Java installation.
set "JAVA_HOME="
set "JAVA_TOOL_OPTIONS="
set "JDK_JAVA_OPTIONS="
set "_JAVA_OPTIONS="
set "CLASSPATH="
"%CD%\runtime\bin\java.exe" -cp "%CD%\lib\*" MainKt
set "RESULT=%ERRORLEVEL%"
popd
if not "%RESULT%"=="0" (
    echo Application exited with an error. See the message above.
    pause
)
exit /b %RESULT%

:missing
echo Application files are missing. Extract the entire portable ZIP before starting.
popd
pause
exit /b 1
