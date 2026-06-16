package com.stock.dao;

import com.stock.model.BonEntree;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BonEntreeDAO {
    private Connection conn;

    public BonEntreeDAO(Connection conn) {
        this.conn = conn;
    }

    public List<BonEntree> findAll() throws SQLException {
        List<BonEntree> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT * FROM BonEntree");
            while (rs.next()) {
                list.add(new BonEntree(rs.getString("numBonEntree"), rs.getString("numProduit"),
                        rs.getInt("qteEntree"), rs.getString("dateEntree")));
            }
        }
        return list;
    }

    public BonEntree findById(String numBonEntree) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM BonEntree WHERE numBonEntree = ?")) {
            stmt.setString(1, numBonEntree);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new BonEntree(rs.getString("numBonEntree"), rs.getString("numProduit"),
                        rs.getInt("qteEntree"), rs.getString("dateEntree"));
            }
        }
        return null;
    }

    public void save(BonEntree b) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO BonEntree (numBonEntree, numProduit, qteEntree, dateEntree) VALUES (?, ?, ?, ?)")) {
            stmt.setString(1, b.getNumBonEntree());
            stmt.setString(2, b.getNumProduit());
            stmt.setInt(3, b.getQteEntree());
            stmt.setString(4, b.getDateEntree());
            stmt.executeUpdate();
        }
    }

    public void delete(String numBonEntree) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM BonEntree WHERE numBonEntree = ?")) {
            stmt.setString(1, numBonEntree);
            stmt.executeUpdate();
        }
    }

    public List<BonEntree> findByProduit(String numProduit) throws SQLException {
        List<BonEntree> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM BonEntree WHERE numProduit = ?")) {
            stmt.setString(1, numProduit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new BonEntree(rs.getString("numBonEntree"), rs.getString("numProduit"),
                        rs.getInt("qteEntree"), rs.getString("dateEntree")));
            }
        }
        return list;
    }
}