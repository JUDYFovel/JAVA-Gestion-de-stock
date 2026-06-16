import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.lang.reflect.Field;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StockClient extends JFrame {

    private static final String BASE_URL = "http://localhost:8080/api";

    private DefaultTableModel produitModel;
    private JTable produitTable;
    private JTextField searchField;

    private DefaultTableModel stateModel;
    private JTable stateTable;
    private JTextField stateSearchField;

    public StockClient() {
        setTitle("Gestion de Stock");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(960, 640);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Produits", buildProductsPanel());
        tabs.addTab("Etat des Stocks", buildStockStatePanel());
        getContentPane().add(tabs, BorderLayout.CENTER);

        loadProduits();
        loadStockState();
    }

    // ================================================================
    //  TAB 1 : LISTE DES PRODUITS
    // ================================================================
    private JPanel buildProductsPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));

        String[] cols = {"NumProduit", "Designation", "Stock"};
        produitModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        produitTable = new JTable(produitModel);
        produitTable.setRowHeight(22);
        produitTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(produitTable);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        top.add(new JLabel("Recherche:"));
        searchField = new JTextField(14);
        top.add(searchField);

        JButton bSearch  = new JButton("Rechercher");
        JButton bRefresh = new JButton("Actualiser");
        JButton bAdd     = new JButton("Ajouter");
        JButton bEdit    = new JButton("Modifier");
        JButton bDel     = new JButton("Supprimer");
        JButton bMvts    = new JButton("Mouvements");
        top.add(bSearch); top.add(bRefresh); top.add(bAdd);
        top.add(bEdit); top.add(bDel); top.add(bMvts);

        bSearch.addActionListener(e -> searchProduits());
        bRefresh.addActionListener(e -> loadProduits());
        bAdd.addActionListener(e -> addProduit());
        bEdit.addActionListener(e -> editProduit());
        bDel.addActionListener(e -> deleteProduit());
        bMvts.addActionListener(e -> showMouvements());

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // ================================================================
    //  TAB 2 : ETAT DES STOCKS
    // ================================================================
    private JPanel buildStockStatePanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));

        String[] cols  = {"#", "Bon", "Date", "Type", "Quantite", "Designation"};
        stateModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        stateTable = new JTable(stateModel);
        stateTable.setRowHeight(24);
        stateTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        stateTable.getColumnModel().getColumn(0).setMaxWidth(40);
        stateTable.getColumnModel().getColumn(1).setMaxWidth(90);
        stateTable.getColumnModel().getColumn(2).setMaxWidth(100);
        stateTable.getColumnModel().getColumn(3).setMaxWidth(80);
        stateTable.getColumnModel().getColumn(4).setMaxWidth(80);
        stateTable.getColumnModel().getColumn(5).setMaxWidth(150);

        stateTable.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    Object typeObj = table.getModel().getValueAt(row, 3);
                    String type = typeObj != null ? typeObj.toString() : "";
                    if ("Produit".equals(type)) {
                        c.setBackground(new Color(173, 216, 230));
                    } else if ("Entree".equals(type)) {
                        c.setBackground(new Color(144, 238, 144));
                    } else if ("Sortie".equals(type)) {
                        c.setBackground(new Color(255, 182, 193));
                    } else {
                        c.setBackground(Color.WHITE);
                    }
                }
                return c;
            }
        });

        JLabel totalEntreesLabel = new JLabel("Total Entrees: 0");
        JLabel totalSortiesLabel = new JLabel("Total Sorties: 0");
        JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        summaryPanel.add(totalEntreesLabel);
        summaryPanel.add(totalSortiesLabel);

        JPanel top = new JPanel(new BorderLayout(5, 5));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        searchPanel.add(new JLabel("Designation contient:"));
        stateSearchField = new JTextField(18);
        searchPanel.add(stateSearchField);
        JButton bLoad = new JButton("Afficher l'etat");
        searchPanel.add(bLoad);
        top.add(searchPanel, BorderLayout.WEST);
        top.add(summaryPanel, BorderLayout.EAST);

        bLoad.addActionListener(e -> loadStockState());

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(stateTable), BorderLayout.CENTER);

        stateTable.putClientProperty("totalEntreesLabel", totalEntreesLabel);
        stateTable.putClientProperty("totalSortiesLabel", totalSortiesLabel);

        return panel;
    }

    private void loadStockState() {
        stateModel.setRowCount(0);
        int totalEntrees = 0;
        int totalSorties = 0;
        int rowNum = 1;

        try {
            String jsonProducts = httpGet(BASE_URL + "/produits");
            List<Produit> productList = parseProduits(jsonProducts);

            String jsonEntrees = httpGet(BASE_URL + "/bonentrees");
            List<BonEntree> entreeList = parseBonEntrees(jsonEntrees);

            String jsonSorties = httpGet(BASE_URL + "/bonsorties");
            List<BonSortie> sortieList = parseBonSorties(jsonSorties);

            Map<String, String> productMap = new HashMap<>();
            for (Produit p : productList) {
                productMap.put(p.numProduit, p.design);
            }

            String kw = stateSearchField != null ? stateSearchField.getText().trim().toLowerCase() : "";

            for (Produit p : productList) {
                String designation = p.design != null ? p.design : "Inconnu";
                if (!kw.isEmpty() && !designation.toLowerCase().contains(kw)) continue;

                stateModel.addRow(new Object[]{rowNum++, "", "", "Produit", "", designation});

                for (BonEntree e : entreeList) {
                    if (e.numProduit != null && e.numProduit.equals(p.numProduit)) {
                        totalEntrees += e.qteEntree;
                        stateModel.addRow(new Object[]{rowNum++, e.numBonEntree, e.dateEntree, "Entree", e.qteEntree, designation});
                    }
                }

                for (BonSortie s : sortieList) {
                    if (s.numProduit != null && s.numProduit.equals(p.numProduit)) {
                        totalSorties += s.qteSortie;
                        stateModel.addRow(new Object[]{rowNum++, s.numBonSortie, s.dateSortie, "Sortie", s.qteSortie, designation});
                    }
                }
            }

            if (stateModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "Aucun mouvement trouve.");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur chargement etat des stocks:\n" + ex.getMessage());
            ex.printStackTrace();
        }

        JLabel totalEntreesLabel = (JLabel) stateTable.getClientProperty("totalEntreesLabel");
        JLabel totalSortiesLabel = (JLabel) stateTable.getClientProperty("totalSortiesLabel");
        if (totalEntreesLabel != null) totalEntreesLabel.setText("Total Entrees: " + totalEntrees);
        if (totalSortiesLabel != null) totalSortiesLabel.setText("Total Sorties: " + totalSorties);
    }

    // ================================================================
    //  CRUD PRODUITS
    // ================================================================
    private void loadProduits() {
        try {
            String json = httpGet(BASE_URL + "/produits");
            List<Produit> list = parseProduits(json);
            produitModel.setRowCount(0);
            for (Produit p : list)
                produitModel.addRow(new Object[]{p.numProduit, p.design, p.stock});
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur chargement produits:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void searchProduits() {
        String kw = searchField.getText().trim();
        if (kw.isEmpty()) { loadProduits(); return; }
        try {
            String json = httpGet(BASE_URL + "/produits/search?keyword=" + URLEncoder.encode(kw, "UTF-8"));
            List<Produit> list = parseProduits(json);
            produitModel.setRowCount(0);
            for (Produit p : list)
                produitModel.addRow(new Object[]{p.numProduit, p.design, p.stock});
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur recherche:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void addProduit() {
        JTextField nF = new JTextField(), dF = new JTextField(), sF = new JTextField();
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        p.add(new JLabel("NumProduit :"));  p.add(nF);
        p.add(new JLabel("Designation :")); p.add(dF);
        p.add(new JLabel("Stock :"));       p.add(sF);
        if (JOptionPane.showConfirmDialog(this, p, "Nouveau Produit",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            httpPost(BASE_URL + "/produits",
                    jsonProduit(nF.getText().trim(), dF.getText().trim(),
                            Integer.parseInt(sF.getText().trim())));
            loadProduits();
            loadStockState();
            JOptionPane.showMessageDialog(this, "Produit ajoute avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur ajout:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void editProduit() {
        int r = produitTable.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un produit."); return; }
        Object numObj = produitModel.getValueAt(r, 0);
        Object desObj = produitModel.getValueAt(r, 1);
        Object stkObj = produitModel.getValueAt(r, 2);
        String num = numObj == null ? "" : numObj.toString();
        String des = desObj == null ? "" : desObj.toString();
        String stk = stkObj == null ? "0" : stkObj.toString();
        if (num.isEmpty()) { JOptionPane.showMessageDialog(this, "Donnee invalide."); return; }

        JTextField nF = new JTextField(num), dF = new JTextField(des), sF = new JTextField(stk);
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        p.add(new JLabel("NumProduit :"));  p.add(nF);
        p.add(new JLabel("Designation :")); p.add(dF);
        p.add(new JLabel("Stock :"));       p.add(sF);
        if (JOptionPane.showConfirmDialog(this, p, "Modifier Produit",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            httpPut(BASE_URL + "/produits/" + num,
                    jsonProduit(num, dF.getText().trim(), Integer.parseInt(sF.getText().trim())));
            loadProduits();
            loadStockState();
            JOptionPane.showMessageDialog(this, "Produit modifie avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur modification:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void deleteProduit() {
        int r = produitTable.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un produit."); return; }
        Object val = produitModel.getValueAt(r, 0);
        if (val == null) { JOptionPane.showMessageDialog(this, "Donnee invalide."); return; }
        String num = val.toString();
        if (JOptionPane.showConfirmDialog(this,
                "Supprimer le produit " + num + " ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            httpDelete(BASE_URL + "/produits/" + num);
            loadProduits();
            loadStockState();
            JOptionPane.showMessageDialog(this, "Suppression effectuee avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur suppression:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // ================================================================
    //  MOUVEMENTS DE STOCK
    // ================================================================
    private void showMouvements() {
        int r = produitTable.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un produit."); return; }

        String numProduit = produitModel.getValueAt(r, 0).toString();
        String design     = produitModel.getValueAt(r, 1).toString();

        JFrame frame = new JFrame("Mouvements de Stock - " + design);
        frame.setSize(660, 420);

        String[] cols = {"#", "N\u00b0 Bon", "Entree", "Sortie", "Date"};
        DefaultTableModel mvModel =
            new DefaultTableModel(cols, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        JTable mvTable = new JTable(mvModel);
        mvTable.setRowHeight(22);
        mvTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        mvTable.getColumnModel().getColumn(0).setMaxWidth(40);
        mvTable.getColumnModel().getColumn(2).setMaxWidth(80);
        mvTable.getColumnModel().getColumn(3).setMaxWidth(80);
        mvTable.getColumnModel().getColumn(4).setMaxWidth(110);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton bE = new JButton("+ Entree");
        JButton bS = new JButton("+ Sortie");
        JButton bEdit = new JButton("Modifier");
        JButton bDel  = new JButton("Supprimer");
        btns.add(bE); btns.add(bS); btns.add(bEdit); btns.add(bDel);

        frame.getContentPane().add(btns,    BorderLayout.NORTH);
        frame.getContentPane().add(new JScrollPane(mvTable), BorderLayout.CENTER);
        frame.setLocationRelativeTo(this);
        frame.setVisible(true);

        loadMouvements(numProduit, mvModel);

        bE.addActionListener(e -> { addBonEntree(numProduit, mvModel); loadProduits(); loadStockState(); });
        bS.addActionListener(e -> { addBonSortie(numProduit, mvModel); loadProduits(); loadStockState(); });
        bEdit.addActionListener(e -> editMovement(mvTable, mvModel, numProduit));
        bDel.addActionListener(e ->  deleteMovement(mvTable, mvModel, numProduit));
    }

    private void loadMouvements(String numProduit, DefaultTableModel model) {
        model.setRowCount(0);
        try {
            List<BonEntree> entrees = parseBonEntrees(
                    httpGet(BASE_URL + "/bonentrees/produit/" + numProduit));
            List<BonSortie> sorties = parseBonSorties(
                    httpGet(BASE_URL + "/bonsorties/produit/" + numProduit));

            List<Object[]> rows = new ArrayList<>();
            for (BonEntree e : entrees)
                if (e.qteEntree > 0)
                    rows.add(new Object[]{0, e.numBonEntree, e.qteEntree, "", e.dateEntree});
            for (BonSortie s : sorties)
                if (s.qteSortie > 0)
                    rows.add(new Object[]{0, s.numBonSortie, "", s.qteSortie, s.dateSortie});

            rows.sort(Comparator.comparing(o -> (String) o[4], Comparator.nullsLast(String::compareTo)));

            int idx = 1;
            for (Object[] row : rows)
                model.addRow(new Object[]{idx++, row[1], row[2], row[3], row[4]});

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur chargement mouvements:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void addBonEntree(String numProduit, DefaultTableModel mvModel) {
        JTextField numF = new JTextField();
        JTextField qteF = new JTextField();
        JSpinner datF   = new JSpinner(new SpinnerDateModel());
        datF.setEditor(new JSpinner.DateEditor(datF, "dd/MM/yy"));
        datF.setValue(new Date());
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        p.add(new JLabel("N\u00b0 Bon:"));   p.add(numF);
        p.add(new JLabel("Quantite:")); p.add(qteF);
        p.add(new JLabel("Date:"));     p.add(datF);
        if (JOptionPane.showConfirmDialog(this, p, "Nouveau Bon Entree",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            String num = numF.getText().trim();
            int    qty = Integer.parseInt(qteF.getText().trim());
            SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yy");
            String dat = fmt.format(datF.getValue());
            httpPost(BASE_URL + "/bonentrees",
                    jsonBonEntree(num, numProduit, qty, dat));
            loadMouvements(numProduit, mvModel);
            JOptionPane.showMessageDialog(this, "Bon d'entree ajoute avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur ajout entree:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void addBonSortie(String numProduit, DefaultTableModel mvModel) {
        JTextField numF = new JTextField();
        JTextField qteF = new JTextField();
        JSpinner datF   = new JSpinner(new SpinnerDateModel());
        datF.setEditor(new JSpinner.DateEditor(datF, "dd/MM/yy"));
        datF.setValue(new Date());
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        p.add(new JLabel("N\u00b0 Bon:"));   p.add(numF);
        p.add(new JLabel("Quantite:")); p.add(qteF);
        p.add(new JLabel("Date:"));     p.add(datF);
        if (JOptionPane.showConfirmDialog(this, p, "Nouveau Bon Sortie",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        try {
            String num = numF.getText().trim();
            int    qty = Integer.parseInt(qteF.getText().trim());
            SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yy");
            String dat = fmt.format(datF.getValue());
            httpPost(BASE_URL + "/bonsorties",
                    jsonBonSortie(num, numProduit, qty, dat));
            loadMouvements(numProduit, mvModel);
            JOptionPane.showMessageDialog(this, "Bon de sortie ajoute avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur ajout sortie:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void editMovement(JTable mvTable, DefaultTableModel model, String numProduit) {
        int r = mvTable.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un mouvement."); return; }

        String numBon  = model.getValueAt(r, 1).toString();
        Object entO    = model.getValueAt(r, 2);
        Object sorO    = model.getValueAt(r, 3);
        String date    = model.getValueAt(r, 4) == null ? "" : model.getValueAt(r, 4).toString();
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yy");

        boolean isEntree = entO != null && !entO.toString().isEmpty();
        int qty = isEntree ? Integer.parseInt(entO.toString()) : Integer.parseInt(sorO.toString());

        JTextField numF = new JTextField(numBon);
        JTextField qteF = new JTextField(String.valueOf(qty));
        JSpinner   datF = new JSpinner(new SpinnerDateModel());
        datF.setEditor(new JSpinner.DateEditor(datF, "dd/MM/yy"));
        datF.setValue(new Date());
        numF.setEditable(false);
        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        p.add(new JLabel("N\u00b0 Bon:"));  p.add(numF);
        p.add(new JLabel("Quantite:"));p.add(qteF);
        p.add(new JLabel("Date:"));    p.add(datF);
        if (JOptionPane.showConfirmDialog(this, p,
                (isEntree ? "Modifier Bon Entree" : "Modifier Bon Sortie"),
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;

        try {
            int newQty = Integer.parseInt(qteF.getText().trim());
            String dat = fmt.format(datF.getValue());
            if (isEntree) {
                httpPut(BASE_URL + "/bonentrees/" + numBon,
                        jsonBonEntree(numBon, numProduit, newQty, dat));
            } else {
                httpPut(BASE_URL + "/bonsorties/" + numBon,
                        jsonBonSortie(numBon, numProduit, newQty, dat));
            }
            loadMouvements(numProduit, model);
            loadProduits();
            loadStockState();
            JOptionPane.showMessageDialog(this, "Mouvement modifie avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur modification:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void deleteMovement(JTable mvTable, DefaultTableModel model, String numProduit) {
        int r = mvTable.getSelectedRow();
        if (r < 0) { JOptionPane.showMessageDialog(this, "Selectionnez un mouvement."); return; }

        String numBon  = model.getValueAt(r, 1).toString();
        Object entO    = model.getValueAt(r, 2);
        boolean isEntree = entO != null && !entO.toString().isEmpty();

        if (JOptionPane.showConfirmDialog(this,
                (isEntree ? "Supprimer le bon entree " : "Supprimer le bon sortie  ")
                        + numBon + " ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        try {
            if (isEntree) {
                httpDelete(BASE_URL + "/bonentrees/" + numBon);
            } else {
                httpDelete(BASE_URL + "/bonsorties/" + numBon);
            }
            loadMouvements(numProduit, model);
            loadProduits();
            loadStockState();
            JOptionPane.showMessageDialog(this,
                    (isEntree ? "Bon d'entree" : "Bon de sortie") + " supprime avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur suppression:\n" + ex.getMessage());
            ex.printStackTrace();
        }
    }

    // ================================================================
    //  HTTP WRAPPERS
    // ================================================================
    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        return readAll(c.getInputStream());
    }

    private void httpPost(String urlStr, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        c.setDoOutput(true);
        c.setConnectTimeout(6000);
        try (OutputStream os = c.getOutputStream()) { os.write(json.getBytes("UTF-8")); }
        readAll(c.getInputStream());
    }

    private void httpPut(String urlStr, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setRequestMethod("PUT");
        c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        c.setDoOutput(true);
        c.setConnectTimeout(6000);
        try (OutputStream os = c.getOutputStream()) { os.write(json.getBytes("UTF-8")); }
        readAll(c.getInputStream());
    }

    private void httpDelete(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setRequestMethod("DELETE");
        c.setConnectTimeout(6000);
        c.getInputStream().close();
    }

    private String readAll(InputStream is) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
        return baos.toString("UTF-8");
    }

    private static String jsonProduit(String num, String design, int stock) {
        return String.format("{\"numProduit\":\"%s\",\"design\":\"%s\",\"stock\":%d}",
                esc(num), esc(design), stock);
    }

    private static String jsonBonEntree(String numBon, String numProduit, int qte, String date) {
        return String.format("{\"numBonEntree\":\"%s\",\"numProduit\":\"%s\",\"qteEntree\":%d,\"dateEntree\":\"%s\"}",
                esc(numBon), esc(numProduit), qte, esc(date));
    }

    private static String jsonBonSortie(String numBon, String numProduit, int qte, String date) {
        return String.format("{\"numBonSortie\":\"%s\",\"numProduit\":\"%s\",\"qteSortie\":%d,\"dateSortie\":\"%s\"}",
                esc(numBon), esc(numProduit), qte, esc(date));
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private <T> List<T> parseJsonArray(String json, java.util.function.Function<String, T> parser) {
        java.util.ArrayList<T> list = new java.util.ArrayList<>();
        String trimmed = json.trim();
        if (trimmed.startsWith("[")) trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed)) return list;

        int depth = 0;
        StringBuilder buf = new StringBuilder();
        for (char c : trimmed.toCharArray()) {
            if (c == '{') depth++;
            else if (c == '}') depth--;
            buf.append(c);
            if (depth == 0 && c == '}') {
                T item = parser.apply(buf.toString().trim());
                if (item != null) list.add(item);
                buf.setLength(0);
            }
        }
        return list;
    }

    private Produit parseProduit(String json) {
        json = json.trim();
        if (json.startsWith("[") && json.endsWith("]")) {
            java.util.List<Produit> list = parseJsonArray(json, this::parseOneProduit);
            return list.isEmpty() ? null : list.get(0);
        }
        return parseOneProduit(json);
    }

    private Produit parseOneProduit(String json) {
        String s = json.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);

        String valStock  = findJsonValue(s, "stock");
        String valDesign = findJsonValue(s, "design");
        String valNum    = findJsonValue(s, "numProduit");

        Produit p = new Produit();
        p.numProduit = valNum;
        p.design     = valDesign;
        try {
            p.stock = Integer.parseInt(valStock);
        } catch (Exception e) {
            p.stock = 0;
        }
        return p;
    }

    private static String findJsonValue(String s, String key) {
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

    private List<Produit> parseProduits(String json) {
        return parseJsonArray(json, this::parseOneProduit);
    }

    private List<BonEntree> parseBonEntrees(String json) {
        return parseJsonArray(json, this::parseOneBonEntree);
    }

    private List<BonSortie> parseBonSorties(String json) {
        return parseJsonArray(json, this::parseOneBonSortie);
    }

    private BonEntree parseOneBonEntree(String json) {
        String s = json.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);
        BonEntree b = new BonEntree();
        b.numBonEntree = findJsonValue(s, "numBonEntree");
        b.numProduit   = findJsonValue(s, "numProduit");
        b.dateEntree   = findJsonValue(s, "dateEntree");
        try {
            b.qteEntree = Integer.parseInt(findJsonValue(s, "qteEntree"));
        } catch (Exception e) {
            b.qteEntree = 0;
        }
        return b;
    }

    private BonSortie parseOneBonSortie(String json) {
        String s = json.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);
        BonSortie b = new BonSortie();
        b.numBonSortie = findJsonValue(s, "numBonSortie");
        b.numProduit   = findJsonValue(s, "numProduit");
        b.dateSortie   = findJsonValue(s, "dateSortie");
        try {
            b.qteSortie = Integer.parseInt(findJsonValue(s, "qteSortie"));
        } catch (Exception e) {
            b.qteSortie = 0;
        }
        return b;
    }

    // ================================================================
    //  POINT D'ENTREE
    // ================================================================
    static class Produit {
        String numProduit, design;
        int stock;
        Produit() {}
        Produit(String n, String d, int s) { numProduit = n; design = d; stock = s; }
    }

    static class BonEntree {
        String numBonEntree, numProduit, dateEntree;
        int qteEntree;
        BonEntree() {}
        BonEntree(String nb, String np, int q, String d) {
            numBonEntree = nb; numProduit = np; qteEntree = q; dateEntree = d;
        }
    }

    static class BonSortie {
        String numBonSortie, numProduit, dateSortie;
        int qteSortie;
        BonSortie() {}
        BonSortie(String nb, String np, int q, String d) {
            numBonSortie = nb; numProduit = np; qteSortie = q; dateSortie = d;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StockClient().setVisible(true));
    }
}
