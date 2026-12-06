@echo off
title LostLink - Campus Lost and Found Platform
cls
echo ======================================================================
echo    Starting LostLink Web Application...
echo    Course: 25CS2831 - Java Programming Lab
echo    Institution: Shiv Nadar University Chennai
echo ======================================================================
echo.
echo    Local URL : http://localhost:8080/
echo    Student   : suryajith@lostlink.edu / student123
echo    Admin     : admin@lostlink.edu     / admin123
echo.
echo ======================================================================
echo.
if exist "target\lostlink-1.0.0.jar" (
    java -jar target\lostlink-1.0.0.jar
) else (
    call mvnw.cmd spring-boot:run
)
pause
