@echo off
cd /d "%~dp0.."
if not exist installer\Daftar\Daftar.exe (echo Run package-windows.bat first. & pause & exit /b 1)
jpackage --type exe --name Daftar --app-version 3.0.0 --app-image installer\Daftar --dest installer --win-menu --win-shortcut --win-dir-chooser --win-per-user-install --vendor Daftar
if errorlevel 1 echo Setup failed. Verify WiX compatibility with your JDK.
pause
