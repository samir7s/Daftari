@echo off
cd /d "%~dp0.."
where javac >nul 2>nul || (echo JDK 17 or newer is required. & pause & exit /b 1)
if not exist build\classes mkdir build\classes
if not exist dist mkdir dist
javac --release 17 -encoding UTF-8 -d build\classes src\main\java\daftar\*.java
if errorlevel 1 goto fail
xcopy /E /I /Y src\main\resources build\classes >nul
if errorlevel 1 goto fail
jar --create --file dist\Daftar.jar --manifest manifest.mf -C build\classes .
if errorlevel 1 goto fail
echo Build complete: dist\Daftar.jar
exit /b 0
:fail
pause
exit /b 1
