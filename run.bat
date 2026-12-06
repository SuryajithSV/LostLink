@echo off
title LostLink - Campus Lost and Found Platform
cls
cd /d "%~dp0"
echo ======================================================================
echo    Starting LostLink Web Application (Demo Mode)...
echo    Course: 25CS2831 - Java Programming Lab
echo    Institution: Shiv Nadar University Chennai
echo ======================================================================
echo.
echo    Local URL : http://localhost:8080/
echo.
echo ======================================================================
echo.
if exist "target\lostlink-1.0.0.jar" (
    java -jar target\lostlink-1.0.0.jar --spring.profiles.active=demo
) else (
    call mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
)
pause
