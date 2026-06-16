#!/bin/bash
# Stock Management System – one-click launcher (Linux / macOS / Git-Bash)
cd "$(dirname "$0")/stock-management"
java -cp "out:lib/jetty-server.jar:lib/jetty-servlet.jar:lib/jetty-util.jar:lib/jetty-io.jar:lib/servlet-api.jar" \
  com.stock.embedded.StockServer
