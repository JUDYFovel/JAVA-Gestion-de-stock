package com.stock.servlet;

import com.stock.dao.*;
import com.stock.model.*;
import com.stock.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.util.List;

public class ProduitServlet extends HttpServlet {
    private ProduitDAO produitDAO;

    @Override
    public void init(ServletConfig config) throws ServletException {
        produitDAO = new ProduitDAO(DatabaseHolder.getConnection());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        try {
            String pathInfo = req.getPathInfo();
            String search = req.getParameter("keyword");
            
            if (pathInfo != null && pathInfo.contains("/search")) {
                out.print(JsonUtil.toJson(produitDAO.search(search != null ? search : "")));
            } else if (pathInfo == null || pathInfo.equals("/")) {
                out.print(JsonUtil.toJson(produitDAO.findAll()));
            } else {
                String id = pathInfo.substring(1);
                Produit p = produitDAO.findById(id);
                out.print(p != null ? JsonUtil.toJson(p) : "{}");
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
            
            Produit p = JsonUtil.fromJsonObject(sb.toString(), Produit.class);
            produitDAO.save(p);
            out.print(JsonUtil.toJson(p));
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
            
            Produit p = JsonUtil.fromJsonObject(sb.toString(), Produit.class);
            p.setNumProduit(id);
            produitDAO.save(p);
            out.print(JsonUtil.toJson(p));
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
            produitDAO.delete(id);
            out.print("{\"status\":\"deleted\"}");
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}