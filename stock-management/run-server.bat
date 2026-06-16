@echo off
echo ============================================
echo  Stock Management Server
echo ============================================

cd /d "%~dp0"

set LIBS=lib\jetty-server.jar;lib\jetty-servlet.jar;lib\jetty-io.jar;lib\jetty-util.jar;lib\servlet-api.jar
set SRC=src\main\java\com\stock
set OUT=out

REM Create output directory if absent
if not exist "%OUT%" mkdir "%OUT%"
if not exist "lib" mkdir lib

REM Download dependencies if jars are missing
echo Checking dependencies...
if not exist lib\servlet-api.jar (  echo Downloading servlet-api...  &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/jakarta/servlet/jakarta.servlet-api/5.0.0/jakarta.servlet-api-5.0.0.jar' -OutFile 'lib\servlet-api.jar'" ) >nul 2>&1
if not exist lib\jetty-server.jar  (  echo Downloading Jetty...     &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-server/9.4.56.v20240826/jetty-server-9.4.56.v20240826.jar' -OutFile 'lib\jetty-server.jar'" ) >nul 2>&1
if not exist lib\jetty-servlet.jar (  echo Downloading Jetty servlet...  &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-servlet/9.4.56.v20240826/jetty-servlet-9.4.56.v20240826.jar' -OutFile 'lib\jetty-servlet.jar'" ) >nul 2>&1
if not exist lib\jetty-util.jar    (  echo Downloading Jetty util...    &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-util/9.4.56.v20240826/jetty-util-9.4.56.v20240826.jar' -OutFile 'lib\jetty-util.jar'" ) >nul 2>&1
if not exist lib\jetty-io.jar      (  echo Downloading Jetty io...      &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-io/9.4.56.v20240826/jetty-io-9.4.56.v20240826.jar' -OutFile 'lib\jetty-io.jar'" ) >nul 2>&1
if not exist lib\jetty-http.jar    (  echo Downloading Jetty http...    &  powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/eclipse/jetty/jetty-http/9.4.56.v20240826/jetty-http-9.4.56.v20240826.jar' -OutFile 'lib\jetty-http.jar'" ) >nul 2>&1

if not exist lib\servlet-api.jar (
    echo ERROR: servlet-api.jar could not be downloaded.
    echo Place the required JARs in the lib/ folder and retry.
    pause
    exit /b 1
)

echo.
echo Compiling...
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

if errorlevel 1 (
    echo.
    echo !! Compilation error !!
    echo Check the error messages above.
    pause
    exit /b 1
)

echo.
echo ============================================
echo  Starting server on http://localhost:8080
echo ============================================
java -cp "out;lib\*" com.stock.embedded.StockServer


