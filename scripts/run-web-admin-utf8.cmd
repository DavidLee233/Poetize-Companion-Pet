@echo off
setlocal
chcp 65001 >nul
set VITE_CJS_IGNORE_WARNING=true
cd /d "%~dp0..\web-admin"
call npm run dev
