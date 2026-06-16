package com.stock.allinone;

import java.util.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.*;

public class StockManagementApp {

    static Map<String, Produit> produits   = new LinkedHashMap<>();
    static List<BonEntree>   entrees       = new ArrayList<>();
    static List<BonSortie>   sorties       = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        initData();
        System.out.println("Donnees initiales chargees : " + produits);

        try (ServerSocket server = new ServerSocket(8080)) {
            System.out.println("Server running on http://localhost:8080");
            while (true) {
                try {
                    Socket socket = server.accept();
                    socket.setSoTimeout(5000);
                    handle(socket);
                    socket.close();
                } catch (IOException e) { e.printStackTrace(); }
            }
        }
    }

    static void initData() {
        produits.put("P001", new Produit("P001", "Blé",  100));
        produits.put("P002", new Produit("P002", "Riz",   200));
    }

    static void handle(Socket socket) {
        try {
            InputStream  rawIn  = socket.getInputStream();
            OutputStream rawOut = socket.getOutputStream();

            BufferedReader in = new BufferedReader(new InputStreamReader(rawIn, StandardCharsets.UTF_8));

            // ── Lire la ligne de requête ───────────────────────────────────
            String reqLine = in.readLine();
            if (reqLine == null) return;

            String[] parts = reqLine.split(" ", 3);
            if (parts.length < 2) return;
            String method  = parts[0];
            String rawPath = parts[1];

            // ── Séparer chemin et query string ────────────────────────────
            int qIdx = rawPath.indexOf('?');
            String path  = qIdx >= 0 ? rawPath.substring(0, qIdx)  : rawPath;
            String query = qIdx >= 0 ? rawPath.substring(qIdx + 1) : "";
            System.out.println("[DEBUG] method=" + method + " path=" + path + " query=" + query);

            // ── Lire les headers ──────────────────────────────────────────
            String header;
            int contentLength = 0;
            while ((header = in.readLine()) != null && !header.isEmpty()) {
                if (header.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(header.split(":", 2)[1].trim());
                }
            }

            // ── Lire le body si POST/PUT ──────────────────────────────────
            StringBuilder body = new StringBuilder();
            if (contentLength > 0) {
                char[] buf = new char[contentLength];
                int total = 0;
                while (total < contentLength) {
                    int r = in.read(buf, total, contentLength - total);
                    if (r <= 0) break;
                    total += r;
                }
                body.append(buf, 0, total);
            }

            // ── Router ────────────────────────────────────────────────────
            Map<String, String> params = parseQuery(query);
            byte[] resp = route(method, path, body.toString(), params);

            // ── Répondre ──────────────────────────────────────────────────
            String head = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: application/json; charset=UTF-8\r\n"
                    + "Content-Length: " + resp.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            rawOut.write(head.getBytes(StandardCharsets.UTF_8));
            rawOut.write(resp);
            rawOut.flush();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query.isEmpty()) return params;
        for (String kv : query.split("&")) {
            String[] p = kv.split("=", 2);
            if (p.length == 2)
                params.put(p[0], URLDecoder.decode(p[1], StandardCharsets.UTF_8));
        }
        return params;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  ROUTEUR
    // ═══════════════════════════════════════════════════════════════════════
    private static byte[] route(String method, String path, String body, Map<String, String> params) throws Exception {
        // ── Produits ─────────────────────────────────────────────────────
        if (path.startsWith("/api/produits")) {
            if ("GET".equals(method) && path.contains("/search")) {
                String kw = params.getOrDefault("keyword", "").toLowerCase();
                return Json.produitsArray(produits.values().stream()
                        .filter(p -> p.design.toLowerCase().contains(kw) || p.numProduit.toLowerCase().contains(kw))
                        .toList());
            }
            String id = path.equals("/api/produits") ? null : path.substring("/api/produits/".length());
            if ("GET".equals(method)) {
                if (id != null) {
                    Produit p = produits.get(id);
                    return (p == null ? "{}" : Json.produit(p)).getBytes();
                }
                return Json.produitsArray(produits.values().stream().toList());
            }
            if ("POST".equals(method)) {
                Produit p = Json.parseProduit(body);
                produits.put(p.numProduit, p);
                return Json.produit(p).getBytes();
            }
            if ("PUT".equals(method) && id != null) {
                Produit p = Json.parseProduit(body);
                p.numProduit = id;
                produits.put(id, p);
                return Json.produit(p).getBytes();
            }
            if ("DELETE".equals(method) && id != null) {
                produits.remove(id);
                return "{\"status\":\"deleted\"}".getBytes();
            }
            return "{\"error\":\"method\"}".getBytes();
        }

        // ── Bons d'entrée ─────────────────────────────────────────────────
        if (path.startsWith("/api/bonentrees")) {
            if ("GET".equals(method)) {
                if (path.startsWith("/api/bonentrees/produit/")) {
                    String pid = path.substring("/api/bonentrees/produit/".length());
                    return Json.entreesArray(entrees.stream().filter(e -> e.numProduit.equals(pid)).toList());
                }
                return Json.entreesArray(entrees);
            }
            if ("POST".equals(method)) {
                BonEntree be = Json.parseBonEntree(body);
                entrees.add(be);
                Produit p = produits.get(be.numProduit);
                if (p != null) p.stock += be.qteEntree;
                System.out.println("[BE->stock] Produit=" + be.numProduit + " +" + be.qteEntree + " => stock=" + (p != null ? p.stock : "N/A"));
                return Json.entree(be).getBytes();
            }
            if ("PUT".equals(method)) {
                String id2 = path.substring("/api/bonentrees/".length());
                for (int i = 0; i < entrees.size(); i++) {
                    if (entrees.get(i).numBonEntree.equals(id2)) {
                        BonEntree old = entrees.get(i);
                        Produit p = produits.get(old.numProduit);
                        if (p != null) {
                            p.stock -= old.qteEntree; // retirer l'effet ancien
                        }
                        BonEntree neu = Json.parseBonEntree(body);
                        entrees.set(i, neu);
                        p = produits.get(neu.numProduit);
                        if (p != null) {
                            p.stock += neu.qteEntree; // ajouter l'effet nouveau
                            System.out.println("[BE->stock] Produit=" + neu.numProduit + " -" + old.qteEntree + " +" + neu.qteEntree + " => stock=" + p.stock);
                        }
                        break;
                    }
                }
                return "{\"status\":\"updated\"}".getBytes();
            }
            if ("DELETE".equals(method)) {
                String id2 = path.substring("/api/bonentrees/".length());
                for (Iterator<BonEntree> it = entrees.iterator(); it.hasNext(); ) {
                    BonEntree e = it.next();
                    if (e.numBonEntree.equals(id2)) {
                        Produit p = produits.get(e.numProduit);
                        if (p != null) {
                            p.stock -= e.qteEntree; // undo entry
                        }
                        it.remove();
                        break;
                    }
                }
                return "{\"status\":\"deleted\"}".getBytes();
            }
            return "{\"error\":\"method\"}".getBytes();
        }

        // ── Bons de sortie ─────────────────────────────────────────────────
        if (path.startsWith("/api/bonsorties")) {
            if ("GET".equals(method)) {
                if (path.startsWith("/api/bonsorties/produit/")) {
                    String pid = path.substring("/api/bonsorties/produit/".length());
                    return Json.sortiesArray(sorties.stream().filter(s -> s.numProduit.equals(pid)).toList());
                }
                return Json.sortiesArray(sorties);
            }
            if ("POST".equals(method)) {
                BonSortie bs = Json.parseBonSortie(body);
                sorties.add(bs);
                Produit p = produits.get(bs.numProduit);
                if (p != null) p.stock -= bs.qteSortie;
                System.out.println("[BS->stock] Produit=" + bs.numProduit + " -" + bs.qteSortie + " => stock=" + (p != null ? p.stock : "N/A"));
                return Json.sortie(bs).getBytes();
            }
            if ("PUT".equals(method)) {
                String id2 = path.substring("/api/bonsorties/".length());
                for (int i = 0; i < sorties.size(); i++) {
                    if (sorties.get(i).numBonSortie.equals(id2)) {
                        BonSortie old = sorties.get(i);
                        Produit p = produits.get(old.numProduit);
                        if (p != null) {
                            p.stock += old.qteSortie; // undo old sortie
                        }
                        BonSortie neu = Json.parseBonSortie(body);
                        sorties.set(i, neu);
                        p = produits.get(neu.numProduit);
                        if (p != null) {
                            p.stock -= neu.qteSortie; // apply new sortie
                            System.out.println("[BS->stock] Produit=" + neu.numProduit + " +" + old.qteSortie + " -" + neu.qteSortie + " => stock=" + p.stock);
                        }
                        break;
                    }
                }
                return "{\"status\":\"updated\"}".getBytes();
            }
            if ("DELETE".equals(method)) {
                String id2 = path.substring("/api/bonsorties/".length());
                for (Iterator<BonSortie> it = sorties.iterator(); it.hasNext(); ) {
                    BonSortie s = it.next();
                    if (s.numBonSortie.equals(id2)) {
                        Produit p = produits.get(s.numProduit);
                        if (p != null) {
                            p.stock += s.qteSortie; // undo sortie
                        }
                        it.remove();
                        break;
                    }
                }
                return "{\"status\":\"deleted\"}".getBytes();
            }
            return "{\"error\":\"method\"}".getBytes();
        }

        return "{\"error\":\"not found\"}".getBytes(StandardCharsets.UTF_8);
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  JSON — écriture explicite, parsing robuste par recherche de clé
    // ═══════════════════════════════════════════════════════════════════════
    static class Json {

        // ── Produit ───────────────────────────────────────────────────────
        static String produit(Produit p) {
            return String.format("{\"numProduit\":\"%s\",\"design\":\"%s\",\"stock\":%d}",
                    esc(p.numProduit), esc(p.design), p.stock);
        }

        static byte[] produitsArray(List<Produit> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(produit(list.get(i)));
            }
            sb.append(']');
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }

        static Produit parseProduit(String s) {
            s = s.trim();
            if (s.isEmpty()) return new Produit("", "", 0);
            return new Produit(findStr(s, "numProduit"), findStr(s, "design"), findInt(s, "stock"));
        }

        // ── BonEntrée ─────────────────────────────────────────────────────
        static String entree(BonEntree e) {
            return String.format("{\"numBonEntree\":\"%s\",\"numProduit\":\"%s\",\"qteEntree\":%d,\"dateEntree\":\"%s\"}",
                    esc(e.numBonEntree), esc(e.numProduit), e.qteEntree, esc(e.dateEntree));
        }

        static byte[] entreesArray(List<BonEntree> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(entree(list.get(i)));
            }
            sb.append(']');
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }

        static BonEntree parseBonEntree(String s) {
            s = s.trim();
            if (s.isEmpty()) return new BonEntree("", "", 0, "");
            return new BonEntree(findStr(s,"numBonEntree"), findStr(s,"numProduit"),
                    findInt(s,"qteEntree"), findStr(s,"dateEntree"));
        }

        // ── BonSortie ─────────────────────────────────────────────────────
        static String sortie(BonSortie s2) {
            return String.format("{\"numBonSortie\":\"%s\",\"numProduit\":\"%s\",\"qteSortie\":%d,\"dateSortie\":\"%s\"}",
                    esc(s2.numBonSortie), esc(s2.numProduit), s2.qteSortie, esc(s2.dateSortie));
        }

        static byte[] sortiesArray(List<BonSortie> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(sortie(list.get(i)));
            }
            sb.append(']');
            return sb.toString().getBytes(StandardCharsets.UTF_8);
        }

        static BonSortie parseBonSortie(String s) {
            s = s.trim();
            if (s.isEmpty()) return new BonSortie("", "", 0, "");
            return new BonSortie(findStr(s,"numBonSortie"), findStr(s,"numProduit"),
                    findInt(s,"qteSortie"), findStr(s,"dateSortie"));
        }

        // ── Extracteurs de champ robustes ────────────────────────────────
        private static int findInt(String s, String key) {
            String marker = "\"" + key + "\":";
            int idx = s.indexOf(marker);
            if (idx < 0) return 0;
            idx += marker.length();
            int end = idx;
            while (end < s.length()
                    && (Character.isDigit(s.charAt(end)) || s.charAt(end) == '-'))
                end++;
            try { return Integer.parseInt(s.substring(idx, end).trim()); }
            catch (NumberFormatException e) { return 0; }
        }

        private static String findStr(String s, String key) {
            String marker = "\"" + key + "\":\"";
            int idx = s.indexOf(marker);
            if (idx < 0) return "";
            idx += marker.length();
            int end = s.indexOf('"', idx);
            return end < 0 ? "" : s.substring(idx, end);
        }

        private static String esc(String s) {
            if (s == null) return "";
            return s.replace("\\","\\\\").replace("\"","\\\"");
        }
    }

    // ── Modèles ───────────────────────────────────────────────────────────
    static class Produit   { String numProduit, design; int stock;
                             Produit() {} Produit(String n, String d, int s) { numProduit=n; design=d; stock=s; } }
    static class BonEntree { String numBonEntree, numProduit, dateEntree; int qteEntree;
                             BonEntree() {} BonEntree(String n, String p, int q, String d) { numBonEntree=n; numProduit=p; qteEntree=q; dateEntree=d; } }
    static class BonSortie { String numBonSortie, numProduit, dateSortie; int qteSortie;
                             BonSortie() {} BonSortie(String n, String p, int q, String d) { numBonSortie=n; numProduit=p; qteSortie=q; dateSortie=d; } }
}
