@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist "out\production\campus-express\com\campus\express\App.class" (
  echo First run, building...
  call build.bat
  if errorlevel 1 exit /b 1
)

java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "out\production\campus-express;lib\mysql-connector-j-9.1.0.jar" com.campus.express.App
pause