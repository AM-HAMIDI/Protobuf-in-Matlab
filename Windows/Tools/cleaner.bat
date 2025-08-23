@echo off
setlocal

:: Fill the namelist with taget folders list (space-seprated)
set "nameList="

:: Loop through each base name, append _package and do something
for %%N in (%nameList%) do (
    set "folderName=%%N_package"
    setlocal enabledelayedexpansion
    if exist "!folderName!" (
        echo Deleting folder: !folderName!
        rmdir /S /Q "!folderName!"
    ) else (
        echo Folder not found: !folderName!
    )
    endlocal
)

echo Done.
pause
