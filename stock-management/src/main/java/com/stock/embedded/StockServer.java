package com.stock.embedded;

import com.stock.dao.*;
import com.stock.model.*;
import com.stock.util.JsonUtil;
import com.stock.servlet.*;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import java.sql.*;

public class StockServer {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Stock Management Server ===");

        String dbUrl    = System.getProperty("db.url",
                        System.getenv().getOrDefault("DB_URL",         "jdbc:h2:mem:stockdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"));
        String dbUser   = System.getProperty("db.user",
                        System.getenv().getOrDefault("DB_USER", "sa"));
        String dbPass   = System.getProperty("db.pass",
                        System.getenv().getOrDefault("DB_PASS", ""));

        System.out.println("Database URL : " + dbUrl);
        System.out.println("Initializing database...");

        // Load driver
        if (dbUrl.startsWith("jdbc:h2")) {
            Class.forName("org.h2.Driver");
        } else if (dbUrl.startsWith("jdbc:mysql")) {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } else if (dbUrl.startsWith("jdbc:postgresql")) {
            Class.forName("org.postgresql.Driver");
        }

        Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPass);
        initDatabase(conn);

        DatabaseHolder.setConnection(conn);

        Server server = new Server(8080);
        ServletContextHandler ctx = new ServletContextHandler(ServletContextHandler.SESSIONS);
        ctx.setContextPath("/");

        ctx.addServlet(new ServletHolder(new ProduitServlet()),   "/api/produits/*");
        ctx.addServlet(new ServletHolder(new BonEntreeServlet()), "/api/bonentrees/*");
        ctx.addServlet(new ServletHolder(new BonSortieServlet()), "/api/bonsorties/*");

        server.setHandler(ctx);
        server.start();

        System.out.println("Server running at http://localhost:8080");
        System.out.println("Endpoints:");
        System.out.println("  GET    /api/produits           – liste tous les produits");
        System.out.println("  GET    /api/produits/{id}       – détail d'un produit");
        System.out.println("  GET    /api/produits/search?keyword=x  – recherche");
        System.out.println("  POST   /api/produits           – créer produit");
        System.out.println("  PUT    /api/produits/{id}       – modifier produit");
        System.out.println("  DELETE /api/produits/{id}       – supprimer produit");
        System.out.println("  GET    /api/bonentrees          – liste tous les bons entrée");
        System.out.println("  GET    /api/bonentrees/produit/{id} – bons entrée d'un produit");
        System.out.println("  POST   /api/bonentrees          – créer bon entrée");
        System.out.println("  PUT    /api/bonentrees/{id}     – modifier bon entrée");
        System.out.println("  DELETE /api/bonentrees/{id}     – supprimer bon entrée");
        System.out.println("  GET    /api/bonsorties           – liste tous les bons sortie");
        System.out.println("  GET    /api/bonsorties/produit/{id}   – bons sortie d'un produit");
        System.out.println("  POST   /api/bonsorties           – créer bon sortie");
        System.out.println("  PUT    /api/bonsorties/{id}      – modifier bon sortie");
        System.out.println("  DELETE /api/bonsorties/{id}      – supprimer bon sortie");
        System.out.println("Press Ctrl+C to stop");
        server.join();
    }

    private static void initDatabase(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS Produit "
                    + "(numProduit VARCHAR(50) PRIMARY KEY, design VARCHAR(100), stock INT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS BonEntree "
                    + "(numBonEntree VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteEntree INT, dateEntree VARCHAR(20))");
            stmt.execute("CREATE TABLE IF NOT EXISTS BonSortie "
                    + "(numBonSortie VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteSortie INT, dateSortie VARCHAR(20))");
            try { stmt.execute("INSERT INTO Produit VALUES ('P001', 'Blé',  100)"); } catch (SQLException ignored) {}
            try { stmt.execute("INSERT INTO Produit VALUES ('P002', 'Riz',   200)"); } catch (SQLException ignored) {}
        }
    }
}