@echo off
setlocal
cd /d "%~dp0"

echo ==============================================
echo  Stock Management System  ???  Demarrage
echo ==============================================
echo.

REM ?????? 1. Compile le serveur (si necessaire) ??????????????????????????????????????????????????????????????????????????????????????????????????????
echo [1/5] Verifie serveur...
if not exist "stock-management\out\com\stock\embedded\StockServer.class" (
    echo         Compilation du serveur...
    call :compile_server
) else (
    echo         Serveur deja compile. [OK]
)
echo.

REM ?????? 2. Compile le client (si n??cessaire) ???????????????????????????????????????????????????????????????????????????????????????????????????????????????
echo [2/5] Verifie client Swing...
if not exist "stock-client\StockClient.class" (
    echo         Compilation du client...
    call :compile_client
) else (
    echo         Client deja compile. [OK]
)
echo.

REM ?????? 3. Demarrer le serveur REST (Jetty + DAO + MySQL) dans une nouvelle fenetre ??????
echo [3/5] Demarrage du serveur REST (port 8080)...
start "Stock Server REST" cmd /k "cd /d %~dp0stock-management && java -cp "out;lib\*" com.stock.embedded.StockServer"
timeout /t 4 /nobreak >nul
echo.

REM ?????? 4. Demarrer le client Swing ????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????
echo [4/5] Demarrage du client Swing...
start "Stock Client" cmd /k "cd /d %~dp0stock-client && java -cp .; StockClient"
timeout /t 2 /nobreak >nul
echo.

echo [5/5] Termine.
echo.
echo  Serveur REST  : http://localhost:8080
echo  Client Swing  : fenetre ouverte
echo.
echo  Appuyez sur une touche pour fermer cette fenetre...
pause >nul
endlocal
exit /b

:compile_server
cd /d "%~dp0stock-management"
set LIBS=lib\jetty-server.jar;lib\jetty-servlet.jar;lib\jetty-util.jar;lib\jetty-io.jar;lib\servlet-api.jar;lib\h2.jar;lib\slf4j-api.jar;lib\slf4j-simple.jar
set SRC=src\main\java\com\stock
set OUT=out
if not exist "%OUT%" mkdir "%OUT%"

REM Tenter de telecharger les JARs si absents
if not exist lib\servlet-api.jar   powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/jakarta/servlet/jakarta.servlet-api/5.0.0/jakarta.servlet-api-5.0.0.jar' -OutFile 'lib\servlet-api.jar'"       >nul 2>&1
if not exist lib\jetty-server.jar  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-server/9.4.56.v20240826/jetty-server-9.4.56.v20240826.jar' -OutFile 'lib\jetty-server.jar'"  >nul 2>&1
if not exist lib\jetty-servlet.jar powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-servlet/9.4.56.v20240826/jetty-servlet-9.4.56.v20240826.jar' -OutFile 'lib\jetty-servlet.jar'" >nul 2>&1
if not exist lib\jetty-util.jar    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-util/9.4.56.v20240826/jetty-util-9.4.56.v20240826.jar' -OutFile 'lib\jetty-util.jar'"    >nul 2>&1
if not exist lib\jetty-io.jar      powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-io/9.4.56.v20240826/jetty-io-9.4.56.v20240826.jar' -OutFile 'lib\jetty-io.jar'"      >nul 2>&1
if not exist lib\jetty-http.jar    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-http/9.4.56.v20240826/jetty-http-9.4.56.v20240826.jar' -OutFile 'lib\jetty-http.jar'"    >nul 2>&1

javac -cp "%LIBS%" -d "%OUT%" ^
    "%SRC%\model\Produit.java" ^
    "%SRC%\model\BonEntree.java" ^
    "%SRC%\model\BonSortie.java" ^
    "%SRC%\dao\DatabaseHolder.java" ^
    "%SRC%\dao\ProduitDAO.java" ^
    "%SRC%\dao\BonEntreeDAO.java" ^
    "%SRC%\dao\BonSortieDAO.java" ^
    "%SRC%\util\JsonUtil.java" ^
    "%SRC%\embedded\StockServer.java" ^
    "%SRC%\servlet\BonEntreeServlet.java" ^
    "%SRC%\servlet\BonSortieServlet.java" ^
    "%SRC%\servlet\ProduitServlet.java"
exit /b

:compile_client
cd /d "%~dp0stock-client"
javac -d . src\StockClient.java
exit /b


