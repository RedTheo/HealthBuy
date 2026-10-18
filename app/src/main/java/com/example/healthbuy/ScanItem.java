package com.example.healthbuy;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "scan_history")
public class ScanItem {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String barcode;
    private String productName;
    private String brand;
    private String nutriScore;
    private String ecoScore;
    private String imageUrl;
    private long timestamp;
    
    // Detailed nutrition info for expansion
    private double calories;
    private double proteins;
    private double fat;
    
    // Additional info for liquids/water
    private double sugar;
    private double sodium;
    private double calcium;
    private double magnesium;
    
    private boolean isFavorite;

    public ScanItem() {
    }

    public ScanItem(String barcode, String productName, String brand, String nutriScore, long timestamp, double calories, double proteins, double fat) {
        this.barcode = barcode;
        this.productName = productName;
        this.brand = brand;
        this.nutriScore = nutriScore;
        this.timestamp = timestamp;
        this.calories = calories;
        this.proteins = proteins;
        this.fat = fat;
        this.isFavorite = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    
    public String getNutriScore() { return nutriScore; }
    public void setNutriScore(String nutriScore) { this.nutriScore = nutriScore; }

    public String getEcoScore() { return ecoScore; }
    public void setEcoScore(String ecoScore) { this.ecoScore = ecoScore; }
    
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public double getCalories() { return calories; }
    public void setCalories(double calories) { this.calories = calories; }

    public double getProteins() { return proteins; }
    public void setProteins(double proteins) { this.proteins = proteins; }

    public double getFat() { return fat; }
    public void setFat(double fat) { this.fat = fat; }

    public double getSugar() { return sugar; }
    public void setSugar(double sugar) { this.sugar = sugar; }

    public double getSodium() { return sodium; }
    public void setSodium(double sodium) { this.sodium = sodium; }

    public double getCalcium() { return calcium; }
    public void setCalcium(double calcium) { this.calcium = calcium; }

    public double getMagnesium() { return magnesium; }
    public void setMagnesium(double magnesium) { this.magnesium = magnesium; }

    public boolean isFavorite() { return isFavorite; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }
}
