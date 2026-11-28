@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

set LIB=lib\mysql-connector-j-9.1.0.jar
set OUT=out\production\campus-express

if not exist "%LIB%" (
  echo [ERROR] MySQL driver not found: %LIB%
  pause
  exit /b 1
)
if not exist "%OUT%" mkdir "%OUT%"

dir /s /b src\main\java\*.java > "%TEMP%\campus_sources.txt"
javac -encoding UTF-8 -d "%OUT%" -cp "%LIB%" @"%TEMP%\campus_sources.txt"
if errorlevel 1 (
  echo.
  echo [ERROR] compile failed, need JDK 17+
  pause
  exit /b 1
)
copy /y src\main\resources\db.properties "%OUT%" >nul
echo [OK] build success: %OUT%