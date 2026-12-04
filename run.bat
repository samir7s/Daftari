@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java 17 or newer is required. Install a JDK and add java to PATH.
  pause
  exit /b 1
)
java -jar "dist\Daftar.jar" %*
if errorlevel 1 pause
