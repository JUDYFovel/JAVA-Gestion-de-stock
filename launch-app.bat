@echo off
title Stock Management - Launching
echo ========================================
echo  Stock Management Application
echo ========================================
echo.

echo [Starting Server...]
start "StockServer" /MIN cmd /c "cd /d C:\Users\canis\Desktop\JAVA\stock-management && java -cp out com.stock.allinone.StockManagementApp"

timeout /t 2 /nobreak >nul

echo [Starting Client...]
start "StockClient" cmd /c "cd /d C:\Users\canis\Desktop\JAVA\stock-client && java StockClient"

echo.
echo Applications launched!
echo - Check the 'StockServer' window for server logs
echo - The 'StockClient' window should show the GUI
echo.
echo Press any key to close this window...
pause >nul