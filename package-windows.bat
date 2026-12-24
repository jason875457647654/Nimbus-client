@echo off
REM Builds Nimbus Client and packages it as a native Windows app with a
REM double-clickable .exe launcher. Run this from the project root on a
REM Windows machine that has JDK 21 installed (jpackage ships with the JDK
REM itself, nothing extra to install for this part).
REM
REM Usage:  package-windows.bat
REM Output: dist\Nimbus Client\Nimbus Client.exe

setlocal

where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: java was not found on PATH. Install JDK 21 and try again.
    exit /b 1
)

where jpackage >nul 2>nul
if errorlevel 1 (
    echo ERROR: jpackage was not found on PATH. It ships with JDK 14+, so
    echo make sure your JDK's bin folder is on PATH, not just a JRE.
    exit /b 1
)

echo === Building the mod ===
call gradlew.bat :mod:build
if errorlevel 1 exit /b 1

echo === Building the launcher (fat jar) ===
call gradlew.bat :launcher:shadowJar
if errorlevel 1 exit /b 1

echo === Staging files ===
if exist dist rmdir /s /q dist
mkdir dist\input
mkdir dist\input\bundled-mod
copy /y launcher\build\libs\nimbus-launcher-*.jar dist\input\app.jar
copy /y mod\build\libs\nimbus-client-*.jar dist\input\bundled-mod\
if not "%~1"=="" copy /y "%~1" dist\input\icon.ico

echo === Running jpackage ===
REM --type app-image needs nothing extra installed and gives you a folder
REM with "Nimbus Client.exe" you can zip up and share as-is.
REM
REM --type exe instead builds a proper installer (Start Menu shortcut,
REM uninstaller) but requires the WiX Toolset (https://wixtoolset.org/)
REM to be installed first. Swap the --type value below if you have it.
jpackage ^
  --input dist\input ^
  --main-jar app.jar ^
  --main-class com.nimbusclient.launcher.LauncherMain ^
  --name "Nimbus Client" ^
  --app-version 0.1.0 ^
  --dest dist ^
  --type app-image ^
  --win-console
REM --win-console keeps a console window open alongside the app so you can see
REM any errors on this first run. Once you've confirmed it launches cleanly,
REM delete that line and re-run this script for a console-free .exe.

if errorlevel 1 (
    echo jpackage failed - see the output above.
    exit /b 1
)

echo.
echo Done. Launch it from: dist\Nimbus Client\Nimbus Client.exe
endlocal
