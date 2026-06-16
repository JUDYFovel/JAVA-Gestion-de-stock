package com.stock.server;

import com.stock.dao.*;
import com.stock.model.*;
import com.stock.util.JsonUtil;
import com.stock.servlet.*;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import java.sql.*;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("Starting Stock Management Server...");
        
        // Initialize database
        Class.forName("org.h2.Driver");
        Connection conn = DriverManager.getConnection("jdbc:h2:mem:stockdb;DB_CLOSE_DELAY=-1", "sa", "");
        initDatabase(conn);
        
        // Store connection for DAOs (simple singleton pattern)
        DatabaseHolder.setConnection(conn);
        
        // Start Jetty
        Server server = new Server(8080);
        ServletContextHandler ctx = new ServletContextHandler(ServletContextHandler.SESSIONS);
        ctx.setContextPath("/");
        
        ctx.addServlet(new ServletHolder(new ProduitServlet()), "/api/produits/*");
        ctx.addServlet(new ServletHolder(new BonEntreeServlet()), "/api/bonentrees/*");
        ctx.addServlet(new ServletHolder(new BonSortieServlet()), "/api/bonsorties/*");
        
        server.setHandler(ctx);
        server.start();
        
        System.out.println("Server started at http://localhost:8080");
        System.out.println("API endpoints:");
        System.out.println("  GET  /api/produits - List products");
        System.out.println("  POST /api/produits - Create product");
        System.out.println("  GET  /api/produits/{id} - Get product");
        System.out.println("  PUT  /api/produits/{id} - Update product");
        System.out.println("  DELETE /api/produits/{id} - Delete product");
        System.out.println("  GET  /api/bonentrees - List entries");
        System.out.println("  GET  /api/bonsorties - List exits");
        
        server.join();
    }
    
    private static void initDatabase(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS Produit (numProduit VARCHAR(50) PRIMARY KEY, design VARCHAR(100), stock INT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS BonEntree (numBonEntree VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteEntree INT, dateEntree VARCHAR(20))");
            stmt.execute("CREATE TABLE IF NOT EXISTS BonSortie (numBonSortie VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteSortie INT, dateSortie VARCHAR(20))");
            try { stmt.execute("INSERT INTO Produit VALUES ('P001', 'Blé', 100)"); } catch (SQLException ignored) {}
            try { stmt.execute("INSERT INTO Produit VALUES ('P002', 'Riz', 200)"); } catch (SQLException ignored) {}
        }
    }
}