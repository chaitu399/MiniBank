@echo off
rem Double-click this file to start the website.
call "%~dp0build.bat" || (pause & exit /b 1)
java -cp "%CP%" com.minibank.WebApp open
pause
