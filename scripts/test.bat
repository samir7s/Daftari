@echo off
cd /d "%~dp0.."
call scripts\build.bat
if errorlevel 1 exit /b 1
if not exist build\test-classes mkdir build\test-classes
javac --release 17 -encoding UTF-8 -cp build\classes -d build\test-classes src\test\java\daftar\*.java
if errorlevel 1 (pause & exit /b 1)
java -cp "build\classes;build\test-classes;dist\lib\hsqldb.jar" daftar.SelfTest --hsql
if errorlevel 1 (pause & exit /b 1)
java -cp "build\classes;build\test-classes;dist\lib\hsqldb.jar" daftar.UpgradeTest
if errorlevel 1 (pause & exit /b 1)
java -cp "build\classes;build\test-classes;dist\lib\hsqldb.jar" daftar.DueRangeTest
if errorlevel 1 (pause & exit /b 1)
pause
