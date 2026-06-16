@echo off
title Stock Management - Serveur
cd /d "%~dp0stock-management"
if not exist out mkdir out
javac -d out src/main/java/com/stock/allinone/StockManagementApp.java 2>nul
if errorlevel 1 (
    echo Compilation error
    pause
    exit /b 1
)
echo Starting server on port 8080...
echo.
java -cp out com.stock.allinone.StockManagementApp