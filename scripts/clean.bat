@echo off
rem Remove the output of build.bat.
setlocal

if "%~1"=="" (set "OUT_DIR=%CD%\build") else (set "OUT_DIR=%~f1")

if not exist "%OUT_DIR%\.protobuf-matlab-build" (
    echo Nothing to clean: %OUT_DIR% was not created by build.bat.
    exit /b 0
)
for %%D in (generated classes tool) do if exist "%OUT_DIR%\%%D" rmdir /s /q "%OUT_DIR%\%%D"
del "%OUT_DIR%\.protobuf-matlab-build"
rmdir "%OUT_DIR%" 2>nul
echo Cleaned %OUT_DIR%
