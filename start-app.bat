@echo off
setlocal
title Gym Class Manager
echo Preparing Gym Class Manager...
echo The first build may take longer while dependencies are downloaded.
echo.
pushd "%~dp0"
if errorlevel 1 (
    echo Unable to open the project directory.
    pause
    exit /b 1
)
call gradlew.bat --console=plain installDist
if errorlevel 1 goto failed
if not exist "build\install\gym-class-manager\bin\gym-class-manager.bat" (
    echo Application launcher was not generated.
    goto failed
)
echo.
echo Starting Gym Class Manager...
call "build\install\gym-class-manager\bin\gym-class-manager.bat"
if errorlevel 1 goto failed
popd
exit /b 0

:failed
echo.
echo Application launch failed. Check the error above, your JDK 21 installation and internet connection.
popd
pause
exit /b 1
