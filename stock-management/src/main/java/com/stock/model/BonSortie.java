package com.stock.model;

public class BonSortie {
    private String numBonSortie;
    private String numProduit;
    private Integer qteSortie;
    private String dateSortie;

    public BonSortie() {}

    public BonSortie(String numBonSortie, String numProduit, Integer qteSortie, String dateSortie) {
        this.numBonSortie = numBonSortie;
        this.numProduit = numProduit;
        this.qteSortie = qteSortie;
        this.dateSortie = dateSortie;
    }

    public String getNumBonSortie() { return numBonSortie; }
    public void setNumBonSortie(String numBonSortie) { this.numBonSortie = numBonSortie; }
    public String getNumProduit() { return numProduit; }
    public void setNumProduit(String numProduit) { this.numProduit = numProduit; }
    public Integer getQteSortie() { return qteSortie; }
    public void setQteSortie(Integer qteSortie) { this.qteSortie = qteSortie; }
    public String getDateSortie() { return dateSortie; }
    public void setDateSortie(String dateSortie) { this.dateSortie = dateSortie; }
}