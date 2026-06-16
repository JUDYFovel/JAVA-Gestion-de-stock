package com.stock.dao;

import com.stock.model.BonSortie;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BonSortieDAO {
    private Connection conn;

    public BonSortieDAO(Connection conn) {
        this.conn = conn;
    }

    public List<BonSortie> findAll() throws SQLException {
        List<BonSortie> list = new ArrayList<>();
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("SELECT * FROM BonSortie");
            while (rs.next()) {
                list.add(new BonSortie(rs.getString("numBonSortie"), rs.getString("numProduit"),
                        rs.getInt("qteSortie"), rs.getString("dateSortie")));
            }
        }
        return list;
    }

    public BonSortie findById(String numBonSortie) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM BonSortie WHERE numBonSortie = ?")) {
            stmt.setString(1, numBonSortie);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new BonSortie(rs.getString("numBonSortie"), rs.getString("numProduit"),
                        rs.getInt("qteSortie"), rs.getString("dateSortie"));
            }
        }
        return null;
    }

    public void save(BonSortie b) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO BonSortie (numBonSortie, numProduit, qteSortie, dateSortie) VALUES (?, ?, ?, ?)")) {
            stmt.setString(1, b.getNumBonSortie());
            stmt.setString(2, b.getNumProduit());
            stmt.setInt(3, b.getQteSortie());
            stmt.setString(4, b.getDateSortie());
            stmt.executeUpdate();
        }
    }

    public void delete(String numBonSortie) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("DELETE FROM BonSortie WHERE numBonSortie = ?")) {
            stmt.setString(1, numBonSortie);
            stmt.executeUpdate();
        }
    }

    public List<BonSortie> findByProduit(String numProduit) throws SQLException {
        List<BonSortie> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("SELECT * FROM BonSortie WHERE numProduit = ?")) {
            stmt.setString(1, numProduit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new BonSortie(rs.getString("numBonSortie"), rs.getString("numProduit"),
                        rs.getInt("qteSortie"), rs.getString("dateSortie")));
            }
        }
        return list;
    }
}