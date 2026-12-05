@echo off
cd /d "%~dp0.."
where jpackage >nul 2>nul || (echo Install JDK 17 or newer first. & pause & exit /b 1)
if not exist dist\Daftar.jar (call scripts\build.bat)
if errorlevel 1 exit /b 1
if not exist installer mkdir installer
if exist installer\Daftar (echo Remove or rename installer\Daftar before rebuilding. & pause & exit /b 1)
jpackage --type app-image --name Daftar --app-version 3.1.1 --icon assets/daftari.ico --input dist --main-jar Daftar.jar --dest installer --vendor Daftar
if errorlevel 1 (pause & exit /b 1)
echo Portable app with bundled Java: installer\Daftar\Daftar.exe
echo Keep the entire Daftar folder together.
echo To create a Setup EXE install a WiX version compatible with your JDK jpackage.
pause
