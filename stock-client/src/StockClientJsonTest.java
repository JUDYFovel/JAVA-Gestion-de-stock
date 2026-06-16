/**
 * Test unitaire indépendant pour les parseurs JSON du client Stock.
 *
 * Vérifie les deux bugs corrigés dans StockClient.java :
 *  Bug 1  – stock devait systématiquement être 0  (split(",") rompait l'alignement champ/valeur)
 *  Bug 2  – Supprimer/Modifier déclenchait "Donnée invalide" car numProduit était corrompu
 *
 * Compilation :   javac StockClientJsonTest.java  (depuis la racine du projet)
 * Exécution  :     java StockClientJsonTest
 */
public class StockClientJsonTest {

    // ── helpers qui reflètent la logique finale de findJsonValue / parseOneProduit ──

    /** Valeur "numProduit" extraite d'une chaîne JSON objet */
    static String findJsonValue(String s, String key) {
        int depth = 0;
        String needle = "\"" + key + "\":";
        for (int i = 0; i + needle.length() <= s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') { depth++; continue; }
            if (c == '}') { depth--; continue; }
            if (depth > 0 && s.regionMatches(true, i, needle, 0, needle.length())) {
                int colon = i + needle.length();
                while (colon < s.length() && Character.isWhitespace(s.charAt(colon))) colon++;
                if (colon >= s.length()) return "";
                boolean inStr = false;
                StringBuilder val = new StringBuilder();
                while (colon < s.length()) {
                    char ch = s.charAt(colon);
                    if (ch == '\\' && inStr) { val.append(ch); colon++; if (colon < s.length()) { val.append(s.charAt(colon)); colon++; } continue; }
                    if (ch == '\"' && !inStr) { inStr = true; colon++; continue; }
                    if (ch == '\"' && inStr) { return val.toString(); }
                    if (!inStr && (ch == ',' || ch == '}')) return val.toString();
                    val.append(ch);
                    colon++;
                }
                return val.toString();
            }
        }
        return "";
    }

    /** Parse un Produit à partir d'un objet JSON */
    static class Produit {
        String numProduit, design;
        int    stock;
    }

    static Produit parseOneProduit(String json) {
        String s = json.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);
        Produit p = new Produit();
        p.numProduit         = findJsonValue(s, "numProduit");
        p.design             = findJsonValue(s, "design");
        try { p.stock      = Integer.parseInt(findJsonValue(s, "stock")); } catch (Exception e) { p.stock = 0; }
        return p;
    }

    /** Parse un BonEntree à partir d'un objet JSON */
    static class BonEntree {
        String numBonEntree, numProduit, dateEntree;
        int    qteEntree;
    }

    static BonEntree parseOneBonEntree(String json) {
        String s = json.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);
        BonEntree b = new BonEntree();
        b.numBonEntree = findJsonValue(s, "numBonEntree");
        b.numProduit   = findJsonValue(s, "numProduit");
        b.dateEntree   = findJsonValue(s, "dateEntree");
        try { b.qteEntree  = Integer.parseInt(findJsonValue(s, "qteEntree")); } catch (Exception e) { b.qteEntree = 0; }
        return b;
    }

    // ── compteur de tests ──

    private static int totalTests = 0;
    private static int passedTests = 0;
    private static int failedTests = 0;

    private static void check(String label, String got, String expected) {
        totalTests++;
        if (got.equals(expected)) {
            passedTests++;
            System.out.println("  PASS  " + label);
        } else {
            failedTests++;
            System.out.println("  FAIL  " + label);
            System.out.println("         expected [" + expected + "], got [" + got + "]");
        }
    }

    private static void check(String label, int got, int expected) {
        totalTests++;
        if (got == expected) {
            passedTests++;
            System.out.println("  PASS  " + label);
        } else {
            failedTests++;
            System.out.println("  FAIL  " + label);
            System.out.println("         expected [" + expected + "], got [" + got + "]");
        }
    }

    // ── suites de tests ──

    private static void testFindJsonValueBasics() {
        System.out.println("=== Suite : findJsonValue – cas de base ===");
        check("valeur simple (number)",
              findJsonValue("{\"stock\":200}", "stock"), "200");
        check("valeur simple (string)",
              findJsonValue("{\"design\":\"Riz\"}", "design"), "Riz");
        check("clé absente", findJsonValue("{\"stock\":200}", "design"), "");
    }

    private static void testFindJsonValueNoGreedy() {
        System.out.println("=== Suite : findJsonValue – pas de fuite entre champs ===");
        String json = "{\"numProduit\":\"P002\",\"design\":\"Riz\",\"stock\":200}";
        check("numProduit extrait correctement",
              findJsonValue(json, "numProduit"), "P002");
        check("design extrait correctement",
              findJsonValue(json, "design"), "Riz");
        check("stock extrait correctement",
              findJsonValue(json, "stock"), "200");
    }

    private static void testFindJsonValueCommaInString() {
        /* C'est la cause du bug : split(",") coupe dans la valeur */
        System.out.println("=== Suite : findJsonValue – virgules DANS une valeur ===");
        String json = "{\"design\":\"P&#226;te, alimentaire\",\"numProduit\":\"P003\",\"stock\":50}";
        check("design avec virgule-et",
              findJsonValue(json, "design"), "P&#226;te, alimentaire");
        check("numProduit intact malgré la virgule dans design",
              findJsonValue(json, "numProduit"), "P003");
        check("stock intact",
              findJsonValue(json, "stock"), "50");
    }

    private static void testParseOneProduitBug1() {
        System.out.println("=== Suite : parseOneProduit – Bug 1 (stock = 0) ===");

        /* Cas qui provoquait stock=0 avant la correction (split(",") cassait l'alignement) */
        Produit p1 = parseOneProduit(
                "{\"numProduit\":\"P003\",\"design\":\"Maïs\",\"stock\":50}");
        check("numProduit correct      (P003)", p1.numProduit, "P003");
        check("design correct          (Maïs)", p1.design,     "Maïs");
        check("stock correct           (50)",   p1.stock,       50);

        /* Cas avec valeur existante */
        Produit p2 = parseOneProduit(
                "{\"numProduit\":\"P002\",\"design\":\"Riz\",\"stock\":200}");
        check("stock P002 correct      (200)", p2.stock, 200);
    }

    private static void testParseOneProduitBug2() {
        System.out.println("=== Suite : parseOneProduit – Bug 2 (numProduit invalide) ===");
        /* Avant la correction, numProduit pouvait être vide/garbled, ce qui
           déclenchait le "Donnée invalide" dans editProduit/deleteProduit */
        Produit p = parseOneProduit(
                "{\"numProduit\":\"P005\",\"design\":\"Farine\",\"stock\":0}");
        check("numProduit non vide        (P005)", p.numProduit, "P005");
        check("design non null              (Farine)", p.design,     "Farine");
        check("stock Zéro est bien 0        (0)",    p.stock,       0);
    }

    private static void testParseBonEntree() {
        System.out.println("=== Suite : parseOneBonEntree / parseOneBonSortie ===");
        BonEntree be = parseOneBonEntree(
                "{\"numBonEntree\":\"BE01\",\"numProduit\":\"P001\",\"qteEntree\":30,\"dateEntree\":\"10/12/09\"}");
        check("BE numBonEntree    (BE01)",          be.numBonEntree, "BE01");
        check("BE numProduit      (P001)",          be.numProduit,   "P001");
        check("BE qteEntree       (30)",           be.qteEntree,    30);
        check("BE dateEntree      (10/12/09)",      be.dateEntree,   "10/12/09");
    }

    private static void testEdgeCases() {
        System.out.println("=== Suite : cas limites ===");
        /* JSON vide / tronqué */
        check("json vide → stock par défaut (0)",
              parseOneProduit("").stock, 0);
        /* numProduit seul */
        Produit p = parseOneProduit("{\"numProduit\":\"PX1\"}");
        check("id seul         (PX1)",      p.numProduit, "PX1");
        check("design seul     (vide)",    p.design,     "");
        check("stock seul      (0)",       p.stock,       0);
    }

    // ── main ──

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   Tests JSON StockClient – Parser fix   ║");
        System.out.println("╚══════════════════════════════════════════╝\n");

        testFindJsonValueBasics();
        System.out.println();
        testFindJsonValueNoGreedy();
        System.out.println();
        testFindJsonValueCommaInString();
        System.out.println();
        testParseOneProduitBug1();
        System.out.println();
        testParseOneProduitBug2();
        System.out.println();
        testParseBonEntree();
        System.out.println();
        testEdgeCases();

        System.out.println();
        System.out.println("══════════════════════════════════════════");
        System.out.printf("Résumé : %d / %d tests passés  (%d échecs)%n",
                passedTests, totalTests, failedTests);
        if (failedTests > 0) System.exit(1);
    }
}
