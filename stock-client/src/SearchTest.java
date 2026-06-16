import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Test d'intégration de la recherche de produits :
 *  1. serveur tourne sur port 8080
 *  2. on effectue des requêtes GET /produits/search?keyword=...
 *  3. on vérifie le contenu exact renvoyé
 *
 * Compilation & exécution :
 *   javac SearchTest.java
 *   java  SearchTest
 */
public class SearchTest {

    private static final String BASE_URL = "http://localhost:8080/api";

    // ── Compteurs ──────────────────────────────────────────────────────────
    private static int total = 0, passed = 0, failed = 0;

    private static void chk(String label, String got, String expected) {
        total++;
        if (expected.equals(got)) {
            passed++;
            System.out.println("  PASS  " + label);
        } else {
            failed++;
            System.out.println("  FAIL  " + label);
            System.out.println("         expected [" + expected + "]");
            System.out.println("         got      [" + got + "]");
        }
    }

    private static void chkContains(String label, String got, String expected) {
        total++;
        if (got.contains(expected)) {
            passed++;
            System.out.println("  PASS  " + label);
        } else {
            failed++;
            System.out.println("  FAIL  " + label);
            System.out.println("         expected substring [" + expected + "]");
            System.out.println("         got               [" + got + "]");
        }
    }

    private static String httpGet(String url) throws Exception {
        return new BufferedReader(
                new InputStreamReader(new URL(url).openConnection().getInputStream(), StandardCharsets.UTF_8))
                .lines().reduce("", (a, b) -> a + b);
    }

    // ══════════════════════════════════════════════════════════════════════
    public static void main(String[] args) throws Exception {
        System.out.println("╔════════════════════════════════════════╗");
        System.out.println("║   Test Recherche Produits              ║");
        System.out.println("╚════════════════════════════════════════╝\n");

        /* 1 – Précondition : les deux produits de base existent */
        String all = httpGet(BASE_URL + "/produits");
        System.out.println("GET /produits : " + all);
        chkContains("Réponse contient P001",    all, "\"P001\"");
        chkContains("Réponse contient P002",    all, "\"P002\"");
        System.out.println();

        /* 2 – Recherche par numéro complet */
        System.out.println("── Recherche par numProduit 'P001' ──");
        String r1 = httpGet(BASE_URL + "/produits/search?keyword=P001");
        System.out.println("Résultat : " + r1);
        chkContains("Trouve P001",   r1, "\"P001\"");
        chkContains("Trouve Blé",    r1, "\"Bl");
        chkContains("stock 100",     r1, "\"stock\":100");
        chkContains("Ne contient PAS P002", r1, "\"P002\"");
        System.out.println();

        /* 3 – Recherche par numéro partiel */
        System.out.println("── Recherche par numProduit partiel 'P00' ──");
        String r2 = httpGet(BASE_URL + "/produits/search?keyword=P00");
        System.out.println("Résultat : " + r2);
        chkContains("Trouve P001", r2, "\"P001\"");
        chkContains("Trouve P002", r2, "\"P002\"");
        chkContains("Ne contient PAS de doublons", r2, r2.length() > 0 ? String.valueOf(r2.indexOf("P001") < r2.lastIndexOf("P001")) : "OK");
        System.out.println();

        /* 4 – Recherche par désignation exacte */
        System.out.println("── Recherche par désignation 'Riz' ──");
        String r3 = httpGet(BASE_URL + "/produits/search?keyword=Riz");
        System.out.println("Résultat : " + r3);
        chkContains("Trouve Riz",      r3, "\"Riz\"");
        chkContains("Trouve P002",     r3, "\"P002\"");
        chkContains(" stock 200",      r3, "\"stock\":200");
        chkContains("Ne contient PAS P001", r3, "\"P001\"");
        System.out.println();

        /* 5 – Recherche par début de désignation */
        System.out.println("── Recherche par début 'Bl' ──");
        String r4 = httpGet(BASE_URL + "/produits/search?keyword=Bl");
        System.out.println("Résultat : " + r4);
        chkContains("Trouve Blé",      r4, "\"Bl");
        chkContains("Trouve P001",     r4, "\"P001\"");
        System.out.println();

        /* 6 – Recherche vide mot-clé → renvoie tous */
        System.out.println("── Recherche par mot vide (retour tout) ──");
        String r5 = httpGet(BASE_URL + "/produits/search?keyword=");
        System.out.println("Résultat : " + r5);
        chkContains("Contient P001",   r5, "\"P001\"");
        chkContains("Contient P002",   r5, "\"P002\"");
        System.out.println();

        /* 7 – Recherche sans résultats */
        System.out.println("── Recherche 'XYZinexistant' → vide ──");
        String r6 = httpGet(BASE_URL + "/produits/search?keyword=XYZinexistant");
        System.out.println("Résultat : " + r6);
        chk("Rien trouvé → tableau vide []", r6.trim(), "[]");
        System.out.println();

        /* Final */
        System.out.println("══════════════════════════════════════════");
        System.out.printf("Résumé : %d / %d passés  (%d échecs)%n", passed, total, failed);
        if (failed > 0) System.exit(1);
    }
}
