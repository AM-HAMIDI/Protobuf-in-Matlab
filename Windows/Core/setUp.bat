@echo off
setlocal enabledelayedexpansion

:: Check arguments
if "%~1"=="" (
    echo Usage: %~nx0 ^<protobuf-java-jar^> ^<protos_directory^>
    echo Example: %~nx0 protobuf-java-3.21.12.jar protoDir
    exit /b 1
)

set "PROTO_JAR=%~1"
set "PROTO_DIR=%~2"
set "OUT_DIR=."

echo Using protobuf jar: %PROTO_JAR%
echo Using protoDir: %PROTO_DIR%
echo Output directory: %OUT_DIR%

:: Step 1: Compile all .proto files
echo Compiling .proto files...
protoc -I="%PROTO_DIR%" --java_out="%OUT_DIR%" "%PROTO_DIR%\*.proto"
if errorlevel 1 (
    echo protoc failed!
    exit /b 1
)

:: Step 2: Get folders ending with _package in OUT_DIR
echo Extracting packages ...
set "PACKAGES="

for /d %%D in ("%OUT_DIR%\*_package") do (
    set "pkg=%%~nxD"
    call :addPackage !pkg!
)

:: Display packages
echo Found packages list:
for %%P in (!PACKAGES!) do echo %%P
echo.

:: Step 3: Compile all generated Java files
echo Compiling generated Java files...
for /r "%OUT_DIR%" %%J in (*.java) do (
    javac -cp "%PROTO_JAR%" "%%J"
    if errorlevel 1 (
        echo javac failed on %%J
        exit /b 1
    )
)

:: Step 4: Compile WrapperGenerator.java
echo Compiling WrapperGenerator.java...
javac -cp "%PROTO_JAR%;%OUT_DIR%" WrapperGenerator.java
if errorlevel 1 (
    echo javac failed on WrapperGenerator.java
    exit /b 1
)

:: Step 5: Run WrapperGenerator for each package
echo Running WrapperGenerator for each package...
for %%P in (!PACKAGES!) do (
    set "PKG_DIR=%OUT_DIR%\%%P"
    if exist "!PKG_DIR!\" (
        java -cp "%PROTO_JAR%;%OUT_DIR%" WrapperGenerator "!PKG_DIR!"
    ) else (
        echo package !PKG_DIR! doesn't exist
    )
)

:: Step 6: Compile generated ProtoBuilder.java files
echo Compiling generated ProtoBuilder.java files...
for %%P in (!PACKAGES!) do (
    set "PKG_DIR=%OUT_DIR%\%%P"
    if exist "!PKG_DIR!\ProtoBuilder.java" (
        echo   → Compiling !PKG_DIR!\ProtoBuilder.java
        javac -cp "%PROTO_JAR%;%OUT_DIR%" "!PKG_DIR!\*.java"
        if errorlevel 1 (
            echo javac failed on ProtoBuilder.java in !PKG_DIR!
            exit /b 1
        )
    ) else (
        echo   → No ProtoBuilder.java found in !PKG_DIR!
    )
)

echo Build completed successfully!
exit /b 0


:: Function to add package if not already in list
:addPackage
setlocal enabledelayedexpansion
set "pkgToAdd=%~1"
set "found="
for %%A in (!PACKAGES!) do (
    if "%%A"=="!pkgToAdd!" set "found=1"
)
if not defined found (
    set "PACKAGES=!PACKAGES! %pkgToAdd%"
)
endlocal & set "PACKAGES=%PACKAGES%"
exit /b
