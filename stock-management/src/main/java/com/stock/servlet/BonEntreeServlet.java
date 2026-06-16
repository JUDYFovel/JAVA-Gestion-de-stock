package com.stock.servlet;

import com.stock.dao.*;
import com.stock.model.*;
import com.stock.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.util.List;

public class BonEntreeServlet extends HttpServlet {
    private BonEntreeDAO bonEntreeDAO;
    private ProduitDAO produitDAO;

    @Override
    public void init(ServletConfig config) throws ServletException {
        bonEntreeDAO = new BonEntreeDAO(DatabaseHolder.getConnection());
        produitDAO = new ProduitDAO(DatabaseHolder.getConnection());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            String pathInfo = req.getPathInfo();
            if (pathInfo == null || pathInfo.equals("/") || pathInfo.equals("/all")) {
                out.print(JsonUtil.toJson(bonEntreeDAO.findAll()));
            } else if (pathInfo.startsWith("/produit/")) {
                out.print(JsonUtil.toJson(bonEntreeDAO.findByProduit(pathInfo.substring(9))));
            } else {
                String id = pathInfo.substring(1);
                BonEntree b = bonEntreeDAO.findById(id);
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
            BonEntree b = JsonUtil.fromJsonObject(sb.toString(), BonEntree.class);
            bonEntreeDAO.save(b);
            produitDAO.updateStock(b.getNumProduit(), b.getQteEntree());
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

            BonEntree updated = JsonUtil.fromJsonObject(sb.toString(), BonEntree.class);
            BonEntree existing = bonEntreeDAO.findById(id);
            if (existing != null) {
                bonEntreeDAO.delete(id);
                bonEntreeDAO.save(updated);
                produitDAO.updateStock(updated.getNumProduit(), updated.getQteEntree());
                out.print(JsonUtil.toJson(updated));
            } else {
                resp.setStatus(404);
                out.print("{\"error\":\"BonEntree not found\"}");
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
            BonEntree b = bonEntreeDAO.findById(id);
            if (b != null) {
                produitDAO.updateStock(b.getNumProduit(), -b.getQteEntree());
                bonEntreeDAO.delete(id);
            }
            out.print("{\"status\":\"deleted\"}");
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
