@echo off
setlocal
chcp 65001 >nul

set "MYSQL_HOST=%MYSQL_HOST%"
if "%MYSQL_HOST%"=="" set "MYSQL_HOST=127.0.0.1"

set "MYSQL_PORT=%MYSQL_PORT%"
if "%MYSQL_PORT%"=="" set "MYSQL_PORT=3306"

set "MYSQL_USER=%MYSQL_USER%"
if "%MYSQL_USER%"=="" set "MYSQL_USER=root"

set "MYSQL_PASSWORD=%MYSQL_PASSWORD%"
if "%MYSQL_PASSWORD%"=="" set "MYSQL_PASSWORD=123456"

set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
set "INIT_SQL=%~dp0..\deploy\sql\init-companion-mysql8.sql"
set "MIGRATE_SQL=%~dp0..\deploy\sql\migrate-poetize-to-companion.sql"
set "SOURCE_SQL=G:\poetize\sql\poetize.sql"

echo [1/4] 创建或刷新 poetize_legacy...
powershell -NoProfile -Command ^
  "$sql = 'DROP DATABASE IF EXISTS `poetize_legacy`; CREATE DATABASE `poetize_legacy` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;';" ^
  "$sql | & '%MYSQL_BIN%' --default-character-set=utf8mb4 -h '%MYSQL_HOST%' -P '%MYSQL_PORT%' -u '%MYSQL_USER%' -p'%MYSQL_PASSWORD%'"
if errorlevel 1 exit /b 1

echo [2/4] 导入 G:\poetize\sql\poetize.sql...
"%MYSQL_BIN%" --default-character-set=utf8mb4 -h %MYSQL_HOST% -P %MYSQL_PORT% -u %MYSQL_USER% -p%MYSQL_PASSWORD% poetize_legacy < "%SOURCE_SQL%"
if errorlevel 1 exit /b 1

echo [3/4] 初始化 companion...
"%MYSQL_BIN%" --default-character-set=utf8mb4 -h %MYSQL_HOST% -P %MYSQL_PORT% -u %MYSQL_USER% -p%MYSQL_PASSWORD% < "%INIT_SQL%"
if errorlevel 1 exit /b 1

echo [4/4] 执行迁移...
"%MYSQL_BIN%" --default-character-set=utf8mb4 -h %MYSQL_HOST% -P %MYSQL_PORT% -u %MYSQL_USER% -p%MYSQL_PASSWORD% < "%MIGRATE_SQL%"
if errorlevel 1 exit /b 1

echo 迁移完成。
