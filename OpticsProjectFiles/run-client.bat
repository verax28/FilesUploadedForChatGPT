@echo off
rem Double-click to start the Thaumic Optics development client in the "Mirror Test" world.
rem The console window stays open: closing it closes the game (the world still saves on a normal quit).
cd /d "%~dp0"
title Thaumic Optics - dev client
call gradlew.bat runClient -PquickPlayWorld="Mirror Test"
if errorlevel 1 (
    echo.
    echo The client exited with an error - the log above says why.
    pause
)
