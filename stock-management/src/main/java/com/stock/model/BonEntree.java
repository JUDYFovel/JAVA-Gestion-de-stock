package com.stock.model;

public class BonEntree {
    private String numBonEntree;
    private String numProduit;
    private Integer qteEntree;
    private String dateEntree;

    public BonEntree() {}

    public BonEntree(String numBonEntree, String numProduit, Integer qteEntree, String dateEntree) {
        this.numBonEntree = numBonEntree;
        this.numProduit = numProduit;
        this.qteEntree = qteEntree;
        this.dateEntree = dateEntree;
    }

    public String getNumBonEntree() { return numBonEntree; }
    public void setNumBonEntree(String numBonEntree) { this.numBonEntree = numBonEntree; }
    public String getNumProduit() { return numProduit; }
    public void setNumProduit(String numProduit) { this.numProduit = numProduit; }
    public Integer getQteEntree() { return qteEntree; }
    public void setQteEntree(Integer qteEntree) { this.qteEntree = qteEntree; }
    public String getDateEntree() { return dateEntree; }
    public void setDateEntree(String dateEntree) { this.dateEntree = dateEntree; }
}