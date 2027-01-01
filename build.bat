@echo off
rem Compiles the project into the out folder. The two start files call this first.
cd /d "%~dp0"
set "JAR=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar"
set "CP=out;%JAR%"
if not exist "%JAR%" (
    echo The MySQL driver was not found. Import this project into your IDE as a Maven project first.
    exit /b 1
)
javac -encoding UTF-8 -d out --source-path src\main\java src\main\java\com\minibank\App.java src\main\java\com\minibank\WebApp.java || exit /b 1
xcopy /e /i /y /q src\main\resources out >nul || exit /b 1
