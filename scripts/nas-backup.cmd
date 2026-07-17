@echo off
setlocal

set BACKUP_DIR=%~dp0..\deploy\volumes\backups
if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"

echo Backup directory: %BACKUP_DIR%
echo Use docker exec against the mysql container to export SQL into this folder.
