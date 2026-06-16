package com.stock.model;

public class Produit {
    private String numProduit;
    private String design;
    private Integer stock;

    public Produit() {}

    public Produit(String numProduit, String design, Integer stock) {
        this.numProduit = numProduit;
        this.design = design;
        this.stock = stock;
    }

    public String getNumProduit() { return numProduit; }
    public void setNumProduit(String numProduit) { this.numProduit = numProduit; }
    public String getDesign() { return design; }
    public void setDesign(String design) { this.design = design; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
}