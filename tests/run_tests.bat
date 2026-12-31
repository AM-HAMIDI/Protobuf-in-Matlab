@echo off
rem Build the test protos and run the smoke test.
setlocal

if "%~1"=="" (
    echo Usage: %~nx0 ^<protobuf-java-jar^>
    exit /b 2
)

set "JAR=%~f1"
set "WORK=%TEMP%\protobuf-matlab-test-%RANDOM%"

call "%~dp0..\scripts\build.bat" "%JAR%" "%~dp0protos" "%WORK%\build"
if errorlevel 1 exit /b 1
javac -cp "%JAR%;%WORK%\build\classes" -d "%WORK%\test" "%~dp0WrapperSmokeTest.java"
if errorlevel 1 exit /b 1
java -cp "%JAR%;%WORK%\build\classes;%WORK%\test" WrapperSmokeTest
if errorlevel 1 exit /b 1
rmdir /s /q "%WORK%"
