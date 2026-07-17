@echo off
setlocal

echo Building server...
cd /d %~dp0..\server
call mvn clean package -DskipTests
if errorlevel 1 exit /b 1

echo Building web-app...
cd /d %~dp0..\web-app
call npm install
call npm run build
if errorlevel 1 exit /b 1

echo Building web-admin...
cd /d %~dp0..\web-admin
call npm install
call npm run build
if errorlevel 1 exit /b 1

echo Build complete.
