package com.stock.servlet;

import com.stock.dao.*;
import com.stock.model.*;
import com.stock.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.util.List;

public class BonSortieServlet extends HttpServlet {
    private BonSortieDAO bonSortieDAO;
    private ProduitDAO produitDAO;

    @Override
    public void init(ServletConfig config) throws ServletException {
        bonSortieDAO = new BonSortieDAO(DatabaseHolder.getConnection());
        produitDAO = new ProduitDAO(DatabaseHolder.getConnection());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            String pathInfo = req.getPathInfo();

            if (pathInfo == null || pathInfo.equals("/") || pathInfo.equals("/all")) {
                out.print(JsonUtil.toJson(bonSortieDAO.findAll()));
            } else if (pathInfo.startsWith("/produit/")) {
                out.print(JsonUtil.toJson(bonSortieDAO.findByProduit(pathInfo.substring(9))));
            } else {
                String id = pathInfo.substring(1);
                BonSortie b = bonSortieDAO.findById(id);
                out.print(b != null ? JsonUtil.toJson(b) : "{}");
            }
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            BufferedReader reader = req.getReader();
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);

            BonSortie b = JsonUtil.fromJsonObject(sb.toString(), BonSortie.class);
            bonSortieDAO.save(b);
            produitDAO.updateStock(b.getNumProduit(), -b.getQteSortie());
            out.print(JsonUtil.toJson(b));
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            String id = req.getPathInfo().substring(1);
            BufferedReader reader = req.getReader();
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);

            BonSortie updated = JsonUtil.fromJsonObject(sb.toString(), BonSortie.class);
            BonSortie existing = bonSortieDAO.findById(id);
            if (existing != null) {
                // Reverse old sortie effect on stock, then apply new sortie
                produitDAO.updateStock(updated.getNumProduit(), existing.getQteSortie());
                bonSortieDAO.delete(id);
                bonSortieDAO.save(updated);
                produitDAO.updateStock(updated.getNumProduit(), -updated.getQteSortie());
                out.print(JsonUtil.toJson(updated));
            } else {
                resp.setStatus(404);
                out.print("{\"error\":\"BonSortie not found\"}");
            }
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            String id = req.getPathInfo().substring(1);
            BonSortie b = bonSortieDAO.findById(id);
            if (b != null) {
                // Removing a BonSortie means stock goes back up
                produitDAO.updateStock(b.getNumProduit(), b.getQteSortie());
                bonSortieDAO.delete(id);
            }
            out.print("{\"status\":\"deleted\"}");
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
