import java.io.OutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Test d'intégration CRUD complet sur le serveur StockManagementApp.
 *
 *  1. Démarrer le serveur sur port 8080 dans un thread dédié
 *  2. Ajouter 3 produits   → vérifier stock exact à l'ajout  (Bug 1)
 *  3. Supprimer + recréer → vérifier que la donnée n'est pas corrompue (Bug 2)
 *  4. Modifier chaque produit → vérifier que numProduit + stock + designation sont corrects
 *
 * Compilation :
 *   javac -d build/classes src/main/java/com/stock/allinone/StockManagementApp.java StockClientCrudTest.java
 * Exécution :
 *   java  -cp build/classes StockClientCrudTest
 */
public class StockClientCrudTest {

    private static final String BASE_URL = "http://localhost:8080/api";

    // ── HTTP helpers ─────────────────────────────────────────────────────────
    private static String httpGet(String url) throws Exception {
        return readAll(new URL(url).openConnection().getInputStream());
    }

    private static void httpPost(String url, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }
        readAll(c.getInputStream());
    }

    private static void httpPut(String url, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("PUT");
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }
        readAll(c.getInputStream());
    }

    private static void httpDelete(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("DELETE");
        c.getInputStream().close();
    }

    private static String readAll(InputStream is) throws Exception {
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
        return baos.toString(StandardCharsets.UTF_8);
    }

    // ── JSON helpers ─────────────────────────────────────────────────────────
    private static String jsonStr(String json, String key) {
        String m = "\"" + key + "\":\"";
        int i = json.indexOf(m);
        if (i < 0) return "";
        i += m.length();
        int j = json.indexOf('"', i);
        return j < 0 ? "" : json.substring(i, j);
    }

    private static int jsonInt(String json, String key) {
        String m = "\"" + key + "\":";
        int i = json.indexOf(m);
        if (i < 0) return -1;
        i += m.length();
        int j = i;
        while (j < json.length() && (Character.isDigit(json.charAt(j)) || json.charAt(j) == '-')) j++;
        try { return Integer.parseInt(json.substring(i, j)); } catch (Exception e) { return -1; }
    }

    private static String jsonProduit(String num, String design, int stock) {
        return String.format("{\"numProduit\":\"%s\",\"design\":\"%s\",\"stock\":%d}",
                esc(num), esc(design), stock);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    // ── Compteurs ────────────────────────────────────────────────────────────
    private static int total = 0, passed = 0, failed = 0;

    private static void chk(String label, String got, String expected) {
        total++;
        if (expected.equals(got)) { passed++; System.out.println("  PASS  " + label); }
        else { failed++; System.out.println("  FAIL  " + label
                + "\n         expected [" + expected + "]\n         got      [" + got + "]"); }
    }

    private static void chkInt(String label, int got, int expected) {
        total++;
        if (got == expected) { passed++; System.out.println("  PASS  " + label); }
        else { failed++; System.out.println("  FAIL  " + label
                + "\n         expected [" + expected + "]\n         got      [" + got + "]"); }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  MAIN
    // ══════════════════════════════════════════════════════════════════════════
    public static void main(String[] args) throws Exception {
        Thread serverThread = new Thread(() -> {
            try { com.stock.allinone.StockManagementApp.main(new String[0]); }
            catch (Exception e) { e.printStackTrace(); }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(1200);

        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║   Test CRUD – Gestion de Stock  (3 produits)           ║");
        System.out.println("╚════════════════════════════════════════════════════════╝\n");

        try {
            testPreconditions();
            testBug2_AddDeleteReRead();
            testBug1_StockPreservedOnCreate();
            testModifyProduct1_Farine();
            testModifyProduct2_Huile();
            testModifyProduct3_Sucre();
        } finally {
            // Nettoyage
            try { httpDelete(BASE_URL + "/produits/P010"); } catch (Exception ignored) {}
            try { httpDelete(BASE_URL + "/produits/P011"); } catch (Exception ignored) {}
            try { httpDelete(BASE_URL + "/produits/P012"); } catch (Exception ignored) {}
        }

        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════");
        System.out.printf("Résumé : %d / %d passés  (%d échecs)%n", passed, total, failed);
        if (failed > 0) System.exit(1);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  PRÉCONDITIONS
    // ══════════════════════════════════════════════════════════════════════════
    private static void testPreconditions() throws Exception {
        System.out.println("── Préconditions ──────────────────────────────────");
        String json = httpGet(BASE_URL + "/produits");
        System.out.println("GET /produits initial : " + json);
        int n = 0;
        for (int i = 0; i < json.length(); i++) if (json.charAt(i) == '{') n++;
        chkInt("Réponse contient des produits (>= 0)", n, 0);  // anciens produits peuvent rester si base vivante
        System.out.println();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUG 2  –  add + delete + re-read = données intactes
    // ══════════════════════════════════════════════════════════════════════════
    private static void testBug2_AddDeleteReRead() throws Exception {
        System.out.println("── Bug 2 – Ajouter / Supprimer / Relire ──────────");

        httpPost(BASE_URL + "/produits", jsonProduit("PBUG2", "Riz-sc", 33));
        String r = httpGet(BASE_URL + "/produits/PBUG2");
        System.out.println("GET PBUG2 (après ajout) : " + r);
        chk("numProduit PBUG2 intact",      jsonStr(r, "numProduit"), "PBUG2");
        chk("design PBUG2 intact",          jsonStr(r, "design"),     "Riz-sc");
        chkInt("stock PBUG2 intact (33)",   jsonInt(r, "stock"),     33);

        httpDelete(BASE_URL + "/produits/PBUG2");
        String empty = httpGet(BASE_URL + "/produits/PBUG2");
        System.out.println("GET PBUG2 (après suppression) : " + empty);
        chk("Suppression → {}", empty.trim(), "{}");
        System.out.println();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  BUG 1  –  stock conservé à la création  (+3 produits)
    // ══════════════════════════════════════════════════════════════════════════
    private static void testBug1_StockPreservedOnCreate() throws Exception {
        System.out.println("── Bug 1 – Stock réservé à la creation ───────────");

        // Produit 1 : stock 75
        httpPost(BASE_URL + "/produits", jsonProduit("P010", "Farine",   75));
        // Produit 2 : stock 150
        httpPost(BASE_URL + "/produits", jsonProduit("P011", "Huile",   150));
        // Produit 3 : stock 0 volontaire
        httpPost(BASE_URL + "/produits", jsonProduit("P012", "Sucre",     0));

        System.out.println("--- Vérification GET individuelle après 3 ajouts ---");

        String p10 = httpGet(BASE_URL + "/produits/P010");
        System.out.println("P010 retour : " + p10);
        chkInt("P010 stock = 75",         jsonInt(p10, "stock"), 75);
        chk("P010 design = Farine",       jsonStr(p10, "design"), "Farine");
        chk("P010 numProduit non vide",   jsonStr(p10, "numProduit"), "P010");

        String p11 = httpGet(BASE_URL + "/produits/P011");
        System.out.println("P011 retour : " + p11);
        chkInt("P011 stock = 150 (Bug 1)", jsonInt(p11, "stock"), 150);
        chk("P011 design = Huile",        jsonStr(p11, "design"), "Huile");
        chk("P011 numProduit non vide",   jsonStr(p11, "numProduit"), "P011");

        String p12 = httpGet(BASE_URL + "/produits/P012");
        System.out.println("P012 retour : " + p12);
        chkInt("P012 stock = 0 (Bug 1)",  jsonInt(p12, "stock"),    0);
        chk("P012 design = Sucre",        jsonStr(p12, "design"),   "Sucre");
        chk("P012 numProduit non vide",   jsonStr(p12, "numProduit"), "P012");
        System.out.println();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  MODIFIER CHAQUE PRODUIT
    // ══════════════════════════════════════════════════════════════════════════
    private static void testModifyProduct1_Farine() throws Exception {
        System.out.println("── Modifier P010 (Farine 75 → 120) ───────────────");
        httpPut(BASE_URL + "/produits/P010", jsonProduit("P010", "Farine blanche", 120));
        String r = httpGet(BASE_URL + "/produits/P010");
        System.out.println("P010 après modif : " + r);
        chk("numProduit intact après modif (Bug 2)",  jsonStr(r, "numProduit"),  "P010");
        chk("design modifie (Farine blanche)",         jsonStr(r, "design"),      "Farine blanche");
        chkInt("stock modifie (120)",                  jsonInt(r, "stock"),         120);
        System.out.println();
    }

    private static void testModifyProduct2_Huile() throws Exception {
        System.out.println("── Modifier P011 (Huile 150 → 90) ────────────────");
        httpPut(BASE_URL + "/produits/P011", jsonProduit("P011", "Huile d'olive", 90));
        String r = httpGet(BASE_URL + "/produits/P011");
        System.out.println("P011 après modif : " + r);
        chk("numProduit intact après modif (Bug 2)",  jsonStr(r, "numProduit"),  "P011");
        chk("design modifie",                         jsonStr(r, "design"),      "Huile d'olive");
        chkInt("stock modifie (90)",                  jsonInt(r, "stock"),          90);
        System.out.println();
    }

    private static void testModifyProduct3_Sucre() throws Exception {
        System.out.println("── Modifier P012 (Sucre 0 → 200) ─────────────────");
        httpPut(BASE_URL + "/produits/P012", jsonProduit("P012", "Sucre en poudre", 200));
        String r = httpGet(BASE_URL + "/produits/P012");
        System.out.println("P012 après modif : " + r);
        chk("numProduit intact après modif (Bug 2)",  jsonStr(r, "numProduit"),  "P012");
        chk("design modifie",                         jsonStr(r, "design"),      "Sucre en poudre");
        chkInt("stock modifie (200)",                 jsonInt(r, "stock"),         200);
        System.out.println();
    }
}
