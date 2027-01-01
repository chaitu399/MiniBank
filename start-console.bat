@echo off
rem Double-click this file to start the console menu.
call "%~dp0build.bat" || (pause & exit /b 1)
java -cp "%CP%" com.minibank.App
pause
