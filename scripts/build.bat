@echo off
rem Compile .proto files into Java classes plus a MATLAB-friendly ProtoBuilder wrapper.
setlocal enabledelayedexpansion

if "%~2"=="" (
    echo Usage: %~nx0 ^<protobuf-java-jar^> ^<proto-dir^> [output-dir]
    exit /b 2
)

set "JAR=%~f1"
set "PROTO_DIR=%~f2"
if "%PROTO_DIR:~-1%"=="\" set "PROTO_DIR=%PROTO_DIR:~0,-1%"
if "%~3"=="" (set "OUT_DIR=%CD%\build") else (set "OUT_DIR=%~f3")
set "GENERATOR=%~dp0..\src\WrapperGenerator.java"
set "MARKER=%OUT_DIR%\.protobuf-matlab-build"

if not exist "%JAR%" (echo Error: protobuf JAR not found: %JAR% & exit /b 1)
if not exist "%PROTO_DIR%\" (echo Error: proto directory not found: %PROTO_DIR% & exit /b 1)

rem Only delete output that an earlier run of this script created.
if not exist "%MARKER%" (
    if exist "%OUT_DIR%\generated" goto :unsafe
    if exist "%OUT_DIR%\classes" goto :unsafe
)
if exist "%OUT_DIR%\generated" rmdir /s /q "%OUT_DIR%\generated"
if exist "%OUT_DIR%\classes" rmdir /s /q "%OUT_DIR%\classes"
mkdir "%OUT_DIR%\generated" "%OUT_DIR%\classes"
if not exist "%OUT_DIR%\tool" mkdir "%OUT_DIR%\tool"
type nul > "%MARKER%"

rem Target Java 8 so that older MATLAB releases can load the classes (override with JAVA_RELEASE).
if not defined JAVA_RELEASE set "JAVA_RELEASE=8"
set "JAVAC_FLAGS=-encoding UTF-8"
javac --release %JAVA_RELEASE% -version >nul 2>&1
if not errorlevel 1 set "JAVAC_FLAGS=%JAVAC_FLAGS% --release %JAVA_RELEASE% -Xlint:-options"

echo ==^> Generating Java sources with protoc
set "PROTOS="
for /r "%PROTO_DIR%" %%F in (*.proto) do set "PROTOS=!PROTOS! "%%F""
if not defined PROTOS (echo Error: no .proto files in %PROTO_DIR% & exit /b 1)
protoc -I="%PROTO_DIR%" --java_out="%OUT_DIR%\generated" !PROTOS!
if errorlevel 1 exit /b 1

echo ==^> Compiling protobuf classes
call :compile *.java
if errorlevel 1 exit /b 1

echo ==^> Generating ProtoBuilder wrappers
javac %JAVAC_FLAGS% -cp "%JAR%" -d "%OUT_DIR%\tool" "%GENERATOR%"
if errorlevel 1 exit /b 1
java -cp "%JAR%;%OUT_DIR%\tool" WrapperGenerator "%OUT_DIR%\classes" "%OUT_DIR%\generated"
if errorlevel 1 exit /b 1

echo ==^> Compiling ProtoBuilder wrappers
call :compile ProtoBuilder.java
if errorlevel 1 exit /b 1

echo Build complete. In MATLAB, run:
echo   javaaddpath({'%JAR%', '%OUT_DIR%\classes'})
exit /b 0

:unsafe
echo Error: %OUT_DIR% already has 'generated' or 'classes' folders that this script did not create.
exit /b 1

rem Compile every generated source matching %1, listed in an argument file.
:compile
set "SOURCES=%OUT_DIR%\sources.txt"
type nul > "%SOURCES%"
for /r "%OUT_DIR%\generated" %%F in (%1) do (
    if exist "%%F" (
        set "FILE=%%F"
        echo "!FILE:\=/!">> "%SOURCES%"
    )
)
javac %JAVAC_FLAGS% -cp "%JAR%;%OUT_DIR%\classes" -d "%OUT_DIR%\classes" "@%SOURCES%"
set "RESULT=%errorlevel%"
del "%SOURCES%"
exit /b %RESULT%
