@echo off
rem Checks the robot code: build, tests, and a short simulation run.
rem Use .\check on Windows, and ./check on Linux, Mac and CodeRunner.
rem This file only finds the right Java. The check itself is tools\RobotCheck.java.
setlocal

rem For a new season, change these two lines here and in the file named check.
set "WPILIB_YEAR=2026"
set "JAVA_VERSION=17"

cd /d "%~dp0"
set "FOUND="
call :try "%PUBLIC%\wpilib\%WPILIB_YEAR%\jdk"
call :try "C:\Users\Public\wpilib\%WPILIB_YEAR%\jdk"
call :try "%JAVA_HOME%"
for /f "delims=" %%J in ('where java 2^>nul') do call :try "%%~dpJ.."

if not defined FOUND goto missing
set "JAVA_HOME=%FOUND%"
"%FOUND%\bin\java.exe" tools\RobotCheck.java %*
exit /b %ERRORLEVEL%

:missing
echo RESULT: COULD NOT CHECK
echo Java %JAVA_VERSION% was not found on this computer.
echo What to do: install WPILib %WPILIB_YEAR%, which includes it, then run the check again.
exit /b 2

:try
if defined FOUND exit /b 0
if not exist "%~1\bin\javac.exe" exit /b 0
"%~1\bin\java.exe" -version 2>&1 | findstr /r /c:"version .%JAVA_VERSION%[^0-9]" >nul
if not errorlevel 1 set "FOUND=%~1"
exit /b 0
