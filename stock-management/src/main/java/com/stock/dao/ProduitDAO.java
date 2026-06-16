package com.stock.dao;

import com.stock.model.Produit;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProduitDAO {
    private Connection conn;

    public ProduitDAO(Connection conn) {
        this.conn = conn;
    }

    public List<Produit> findAll() throws SQLException {
        List<Produit> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT * FROM Produit");
            while (rs.next()) {
                list.add(new Produit(rs.getString("numProduit"), rs.getString("design"), rs.getInt("stock")));
            }
        }
        return list;
    }

    public Produit findById(String numProduit) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM Produit WHERE numProduit = ?")) {
            stmt.setString(1, numProduit);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Produit(rs.getString("numProduit"), rs.getString("design"), rs.getInt("stock"));
            }
        }
        return null;
    }

    public void save(Produit p) throws SQLException {
        try {
            PreparedStatement stmt = conn.prepareStatement(
                    "INSERT INTO Produit (numProduit, design, stock) VALUES (?, ?, ?)");
            stmt.setString(1, p.getNumProduit());
            stmt.setString(2, p.getDesign());
            stmt.setInt(3, p.getStock());
            stmt.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 23505 || e.getMessage().contains("duplicate")) {
                try (PreparedStatement stmt = conn.prepareStatement(
                        "UPDATE Produit SET design=?, stock=? WHERE numProduit=?")) {
                    stmt.setString(1, p.getDesign());
                    stmt.setInt(2, p.getStock());
                    stmt.setString(3, p.getNumProduit());
                    stmt.executeUpdate();
                }
            } else {
                throw e;
            }
        }
    }

    public void delete(String numProduit) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM Produit WHERE numProduit = ?")) {
            stmt.setString(1, numProduit);
            stmt.executeUpdate();
        }
    }

    public List<Produit> search(String keyword) throws SQLException {
        List<Produit> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT * FROM Produit WHERE numProduit LIKE ? OR design LIKE ?")) {
            stmt.setString(1, "%" + keyword + "%");
            stmt.setString(2, "%" + keyword + "%");
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Produit(rs.getString("numProduit"), rs.getString("design"), rs.getInt("stock")));
            }
        }
        return list;
    }

    public void updateStock(String numProduit, int delta) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE Produit SET stock = stock + ? WHERE numProduit = ?")) {
            stmt.setInt(1, delta);
            stmt.setString(2, numProduit);
            stmt.executeUpdate();
        }
    }
}