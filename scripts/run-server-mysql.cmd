@echo off
setlocal
chcp 65001 >nul
set "LOCAL_ENV=%~dp0..\.run\.env"
if exist "%LOCAL_ENV%" (
  for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%LOCAL_ENV%") do (
    if not "%%A"=="" set "%%A=%%B"
  )
)
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8
if "%SPRING_DATASOURCE_URL%"=="" set SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/companion?useUnicode=true^&characterEncoding=utf8^&useSSL=false^&allowPublicKeyRetrieval=true^&serverTimezone=Asia/Shanghai
if "%SPRING_DATASOURCE_USERNAME%"=="" set SPRING_DATASOURCE_USERNAME=root
if "%SPRING_DATASOURCE_PASSWORD%"=="" set SPRING_DATASOURCE_PASSWORD=root
call "%~dp0..\.tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
