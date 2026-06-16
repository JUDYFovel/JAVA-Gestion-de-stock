import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.*;
import java.util.List;

/**
 * Simple stock management application with a table view and a stock chart.
 */
public class StockApp extends JFrame {
    static Map<String, Produit> produits = new HashMap<>();
    static List<BonEntree> entrees = new ArrayList<>();
    static List<BonSortie> sorties = new ArrayList<>();
    static {
        produits.put("P001", new Produit("P001", "Blé", 100));
        produits.put("P002", new Produit("P002", "Riz", 200));
        // Sample entrees and sorties
        entrees.add(new BonEntree("BE001", "P001", 50, "10/05/26"));
        entrees.add(new BonEntree("BE002", "P002", 30, "12/05/26"));
        sorties.add(new BonSortie("BS001", "P001", 20, "11/05/26"));
        sorties.add(new BonSortie("BS002", "P002", 10, "13/05/26"));
    }

    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private StockChartPanel chartPanel; // panel for drawing the stock chart
    private JTable stateTable;
    private DefaultTableModel stateModel;

    public StockApp() {
        setTitle("Gestion de Stock");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        initUI();
        loadProduits();
    }

    void initUI() {
        // Tabbed pane: Produits | État des Stocks
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Produits", createTablePanel());
        tabbedPane.addTab("État des Stocks", createStatePanel());
        getContentPane().add(tabbedPane, BorderLayout.CENTER);

        // Top panel with controls
        JPanel top = new JPanel(new FlowLayout());
        top.add(new JLabel("Recherche:"));
        searchField = new JTextField(15);
        JButton searchBtn = new JButton("Rechercher");
        JButton refreshBtn = new JButton("Actualiser");
        JButton addBtn = new JButton("Ajouter");
        JButton editBtn = new JButton("Modifier");
        JButton delBtn = new JButton("Supprimer");

        top.add(searchField);
        top.add(searchBtn);
        top.add(refreshBtn);
        top.add(addBtn);
        top.add(editBtn);
        top.add(delBtn);

        searchBtn.addActionListener(e -> search());
        refreshBtn.addActionListener(e -> refresh());
        addBtn.addActionListener(e -> add());
        editBtn.addActionListener(e -> edit());
        delBtn.addActionListener(e -> delete());

        getContentPane().add(top, BorderLayout.NORTH);
    }

    /** Build the panel containing the product table */
    private JPanel createTablePanel() {
        String[] columns = {"NumProduit", "Design", "Stock"};
        tableModel = new DefaultTableModel(columns, 0);
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    /** Build the panel containing the stock chart */
    private JPanel createChartPanel() {
        chartPanel = new StockChartPanel();
        chartPanel.setPreferredSize(new Dimension(800, 400));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(chartPanel, BorderLayout.CENTER);
        return panel;
    }

    private static final int ROW_PRODUCT = 0;
    private static final int ROW_MOVEMENT = 1;

    /** Build the panel showing the stock state grouped by product */
    private JPanel createStatePanel() {
        String[] columns = {"#", "Bon", "Date", "Type", "Quantité", "Désignation"};
        stateModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            Class<?>[] columnTypes = new Class<?>[]{
                Object.class, Object.class, Object.class,
                Object.class, Object.class, Object.class
            };

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnTypes[columnIndex];
            }
        };
        stateTable = new JTable(stateModel) {
            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                Object typeObj = stateModel.getValueAt(row, 3);
                String type = typeObj != null ? typeObj.toString() : "";
                if ("Produit".equals(type)) {
                    c.setBackground(new Color(230, 240, 255));
                } else if ("Entrée".equals(type)) {
                    c.setBackground(new Color(230, 255, 230));
                } else if ("Sortie".equals(type)) {
                    c.setBackground(new Color(255, 230, 230));
                } else {
                    c.setBackground(Color.WHITE);
                }
                return c;
            }
        };
        stateTable.setFillsViewportHeight(true);
        stateTable.setRowHeight(18);

        // Load data
        loadStateData();

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(stateTable), BorderLayout.CENTER);
        return panel;
    }

    /** Load or reload the state data (entries and exits grouped by product) into the table */
    private void loadStateData() {
        stateModel.setRowCount(0);
        int rowNum = 1;

        for (Produit p : produits.values()) {
            // Product header row
            stateModel.addRow(new Object[]{
                rowNum++, "", "", "Produit", p.stock, p.design
            });

            // Entrée rows for this product
            for (BonEntree be : entrees) {
                if (be.numProduit.equals(p.numProduit)) {
                    stateModel.addRow(new Object[]{
                        rowNum++, be.numBonEntree, be.dateEntree, "Entrée", be.qteEntree, p.design
                    });
                }
            }

            // Sortie rows for this product
            for (BonSortie bs : sorties) {
                if (bs.numProduit.equals(p.numProduit)) {
                    stateModel.addRow(new Object[]{
                        rowNum++, bs.numBonSortie, bs.dateSortie, "Sortie", bs.qteSortie, p.design
                    });
                }
            }
        }
    }

    void loadProduits() {
        tableModel.setRowCount(0);
        produits.values().forEach(p -> tableModel.addRow(new Object[]{p.numProduit, p.design, p.stock}));
        // Refresh chart after data change
        if (chartPanel != null) {
            chartPanel.repaint();
        }
    }

    void search() {
        String q = searchField.getText().toLowerCase();
        tableModel.setRowCount(0);
        produits.values().stream()
                .filter(p -> p.numProduit.toLowerCase().contains(q) || p.design.toLowerCase().contains(q))
                .forEach(p -> tableModel.addRow(new Object[]{p.numProduit, p.design, p.stock}));
        if (chartPanel != null) {
            chartPanel.repaint();
        }
    }

    void refresh() {
        loadProduits();
        loadStateData();
    }

    void add() {
        JTextField num = new JTextField(), des = new JTextField(), stk = new JTextField();
        JPanel p = new JPanel(new GridLayout(0, 2));
        p.add(new JLabel("Code:")); p.add(num);
        p.add(new JLabel("Design:")); p.add(des);
        p.add(new JLabel("Stock:")); p.add(stk);

        if (JOptionPane.showConfirmDialog(this, p, "Nouveau", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            produits.put(num.getText(), new Produit(num.getText(), des.getText(), Integer.parseInt(stk.getText())));
            loadProduits();
        }
    }

    void edit() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        String id = tableModel.getValueAt(r, 0).toString();
        Produit p = produits.get(id);
        JTextField num = new JTextField(p.numProduit);
        JTextField des = new JTextField(p.design);
        JTextField stk = new JTextField(String.valueOf(p.stock));
        JPanel pan = new JPanel(new GridLayout(0, 2));
        pan.add(new JLabel("Code:")); pan.add(num);
        pan.add(new JLabel("Design:")); pan.add(des);
        pan.add(new JLabel("Stock:")); pan.add(stk);
        if (JOptionPane.showConfirmDialog(this, pan, "Modifier", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            produits.put(num.getText(), new Produit(num.getText(), des.getText(), Integer.parseInt(stk.getText())));
            loadProduits();
        }
    }

    void delete() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        produits.remove(tableModel.getValueAt(r, 0).toString());
        loadProduits();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StockApp().setVisible(true));
    }

    /** Inner class to draw a simple bar chart of product stocks */
    class StockChartPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            int padding = 50;
            int chartWidth = width - 2 * padding;
            int chartHeight = height - 2 * padding;

            // Draw axes
            g2.setColor(Color.BLACK);
            g2.drawLine(padding, height - padding, width - padding, height - padding); // X axis
            g2.drawLine(padding, height - padding, padding, padding); // Y axis

            // Determine max stock for scaling
            int maxStock = 0;
            for (Produit p : produits.values()) {
                if (p.stock > maxStock) maxStock = p.stock;
            }
            if (maxStock == 0) maxStock = 1; // avoid division by zero

            // Draw bars
            int n = produits.size();
            if (n > 0) {
                int barWidth = chartWidth / (n * 2); // leave space between bars
                int x = padding + barWidth; // start position
                int index = 0;
                for (Map.Entry<String, Produit> entry : produits.entrySet()) {
                    Produit p = entry.getValue();
                    int barHeight = (int) ((double) p.stock / maxStock * chartHeight);
                    int y = height - padding - barHeight;

                    // Draw bar
                    g2.setColor(new Color(70, 130, 180)); // steel blue
                    g2.fillRect(x, y, barWidth, barHeight);
                    g2.setColor(Color.BLACK);
                    g2.drawRect(x, y, barWidth, barHeight);

                    // Draw label (product code) below bar
                    FontMetrics fm = g2.getFontMetrics();
                    String label = entry.getKey();
                    int labelWidth = fm.stringWidth(label);
                    int labelX = x + (barWidth - labelWidth) / 2;
                    int labelY = height - padding + fm.getAscent();
                    g2.drawString(label, labelX, labelY);

                    // Draw value on top of bar
                    String value = String.valueOf(p.stock);
                    int valueWidth = fm.stringWidth(value);
                    int valueX = x + (barWidth - valueWidth) / 2;
                    int valueY = y - 5;
                    g2.drawString(value, valueX, valueY);

                    x += 2 * barWidth; // move to next bar position
                    index++;
                }
            }

            // Draw title
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 16f));
            FontMetrics titleFm = g2.getFontMetrics();
            String title = "Stock des produits";
            int titleWidth = titleFm.stringWidth(title);
            g2.drawString(title, (width - titleWidth) / 2, padding - 10);
        }
    }

    static class Produit { 
        String numProduit, design; 
        int stock; 
        Produit() {} 
        Produit(String n, String d, int s) { 
            numProduit=n; 
            design=d; 
            stock=s; 
        } 
    }
    static class BonEntree { 
        String numBonEntree, numProduit, dateEntree; 
        int qteEntree; 
        BonEntree() {} 
        BonEntree(String nb, String np, int q, String d) { 
            numBonEntree=nb; 
            numProduit=np; 
            qteEntree=q; 
            dateEntree=d; 
        } 
    }
    static class BonSortie { 
        String numBonSortie, numProduit, dateSortie; 
        int qteSortie; 
        BonSortie() {} 
        BonSortie(String nb, String np, int q, String d) { 
            numBonSortie=nb; 
            numProduit=np; 
            qteSortie=q; 
            dateSortie=d; 
        } 
    }
}