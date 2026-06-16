package com.stock.test;

import com.stock.dao.*;
import com.stock.model.*;
import java.sql.*;
import java.util.List;

public class StockTest {
    private static Connection conn;
    private static ProduitDAO produitDAO;
    private static BonEntreeDAO bonEntreeDAO;
    private static BonSortieDAO bonSortieDAO;

    public static void main(String[] args) {
        try {
            initDatabase();
            
            runTests();
            
            conn.close();
            System.out.println("\n=== ALL TESTS PASSED ===");
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void initDatabase() throws Exception {
        Class.forName("org.h2.Driver");
        conn = DriverManager.getConnection("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1", "sa", "");
        
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE Produit (numProduit VARCHAR(50) PRIMARY KEY, design VARCHAR(100), stock INT)");
            stmt.execute("CREATE TABLE BonEntree (numBonEntree VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteEntree INT, dateEntree VARCHAR(20))");
            stmt.execute("CREATE TABLE BonSortie (numBonSortie VARCHAR(50) PRIMARY KEY, numProduit VARCHAR(50), qteSortie INT, dateSortie VARCHAR(20))");
            stmt.execute("INSERT INTO Produit VALUES ('P001', 'Blé', 100)");
            stmt.execute("INSERT INTO Produit VALUES ('P002', 'Riz', 200)");
        }
        
        produitDAO = new ProduitDAO(conn);
        bonEntreeDAO = new BonEntreeDAO(conn);
        bonSortieDAO = new BonSortieDAO(conn);
    }

    private static void runTests() throws Exception {
        testListProduits();
        testAddProduit();
        testAddBonEntree();
        testStockApresEntree();
        testAddBonSortie();
        testStockApresSortie();
        testMouvements();
        testSearch();
        testDelete();
    }

    private static void testListProduits() throws SQLException {
        System.out.println("Test 1: Liste des produits");
        List<Produit> produits = produitDAO.findAll();
        assert produits.size() == 2 : "Expected 2 products";
        System.out.println("  PASS - Found " + produits.size() + " products");
    }

    private static void testAddProduit() throws SQLException {
        System.out.println("Test 2: Ajouter un produit");
        Produit p = new Produit("P003", "Maïs", 50);
        produitDAO.save(p);
        Produit found = produitDAO.findById("P003");
        assert found != null : "Product not found";
        assert found.getDesign().equals("Maïs") : "Design mismatch";
        System.out.println("  PASS - Product P003 added");
    }

    private static void testAddBonEntree() throws SQLException {
        System.out.println("Test 3: Ajouter un bon d'entrée");
        BonEntree e = new BonEntree("BE01", "P001", 30, "10/12/09");
        bonEntreeDAO.save(e);
        BonEntree found = bonEntreeDAO.findById("BE01");
        assert found != null : "BonEntree not found";
        System.out.println("  PASS - Bon entrée BE01 added");
    }

    private static void testStockApresEntree() throws SQLException {
        System.out.println("Test 4: Stock après entrée");
        produitDAO.updateStock("P001", 30);
        Produit p = produitDAO.findById("P001");
        assert p.getStock() == 130 : "Expected stock 130, got " + p.getStock();
        System.out.println("  PASS - Stock = 130");
    }

    private static void testAddBonSortie() throws SQLException {
        System.out.println("Test 5: Ajouter un bon de sortie");
        BonSortie s = new BonSortie("BS01", "P001", 25, "25/02/10");
        bonSortieDAO.save(s);
        BonSortie found = bonSortieDAO.findById("BS01");
        assert found != null : "BonSortie not found";
        System.out.println("  PASS - Bon sortie BS01 added");
    }

    private static void testStockApresSortie() throws SQLException {
        System.out.println("Test 6: Stock après sortie");
        produitDAO.updateStock("P001", -25);
        Produit p = produitDAO.findById("P001");
        assert p.getStock() == 105 : "Expected stock 105, got " + p.getStock();
        System.out.println("  PASS - Stock = 105");
    }

    private static void testMouvements() throws SQLException {
        System.out.println("Test 7: Mouvements de stock");
        List<BonEntree> entrees = bonEntreeDAO.findByProduit("P001");
        List<BonSortie> sorties = bonSortieDAO.findByProduit("P001");
        assert entrees.size() == 1 : "Expected 1 entrée";
        assert sorties.size() == 1 : "Expected 1 sortie";
        System.out.println("  PASS - 1 entrée, 1 sortie");
    }

    private static void testSearch() throws SQLException {
        System.out.println("Test 8: Recherche");
        List<Produit> results = produitDAO.search("Blé");
        assert results.size() == 1 : "Expected 1 result for 'Blé'";
        assert results.get(0).getNumProduit().equals("P001") : "Wrong product";
        System.out.println("  PASS - Search works");
    }

    private static void testDelete() throws SQLException {
        System.out.println("Test 9: Suppression");
        produitDAO.delete("P003");
        Produit p = produitDAO.findById("P003");
        assert p == null : "Product should be deleted";
        System.out.println("  PASS - Product P003 deleted");
    }
}