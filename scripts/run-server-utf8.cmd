@echo off
setlocal
chcp 65001 >nul
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8
call "%~dp0..\.tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
