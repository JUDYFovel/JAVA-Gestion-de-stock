package com.stock.dao;

import java.sql.Connection;

public class DatabaseHolder {
    private static Connection connection;
    
    public static void setConnection(Connection conn) {
        connection = conn;
    }
    
    public static Connection getConnection() {
        return connection;
    }
}