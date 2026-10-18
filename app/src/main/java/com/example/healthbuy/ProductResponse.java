package com.example.healthbuy;

import com.google.gson.annotations.SerializedName;

public class ProductResponse {
    @SerializedName("status")
    private int status;

    @SerializedName("product")
    private Product product;

    public int getStatus() {
        return status;
    }

    public Product getProduct() {
        return product;
    }

    public static class Product {
        @SerializedName("product_name")
        private String productName;

        @SerializedName("brands")
        private String brands;

        @SerializedName("nutriscore_grade")
        private String nutriScore;

        @SerializedName("ecoscore_grade")
        private String ecoScore;

        @SerializedName("price")
        private String price;

        @SerializedName("nutriments")
        private Nutriments nutriments;

        @SerializedName("image_url")
        private String imageUrl;
        
        @SerializedName("image_front_url")
        private String imageFrontUrl;
        
        @SerializedName("image_small_url")
        private String imageSmallUrl;

        public String getProductName() {
            return productName;
        }

        public String getBrands() {
            return brands;
        }

        public String getNutriScore() {
            return nutriScore;
        }

        public String getEcoScore() {
            return ecoScore;
        }

        public String getPrice() {
            return price;
        }

        public Nutriments getNutriments() {
            return nutriments;
        }

        public String getImageUrl() {
            if (imageFrontUrl != null && !imageFrontUrl.isEmpty()) return imageFrontUrl;
            if (imageUrl != null && !imageUrl.isEmpty()) return imageUrl;
            return imageSmallUrl;
        }
    }

    public static class Nutriments {
        @SerializedName("energy-kcal_100g")
        private double energyKcal;

        @SerializedName("proteins_100g")
        private double proteins;

        @SerializedName("fat_100g")
        private double fat;

        @SerializedName("carbohydrates_100g")
        private double carbohydrates;
        
        @SerializedName("sugars_100g")
        private double sugars;
        
        @SerializedName("sodium_100g")
        private double sodium;

        @SerializedName("calcium_100g")
        private double calcium;

        @SerializedName("magnesium_100g")
        private double magnesium;

        public double getEnergyKcal() {
            return energyKcal;
        }

        public double getProteins() {
            return proteins;
        }

        public double getFat() {
            return fat;
        }

        public double getCarbohydrates() {
            return carbohydrates;
        }

        public double getSugars() {
            return sugars;
        }

        public double getSodium() {
            return sodium;
        }

        public double getCalcium() {
            return calcium;
        }

        public double getMagnesium() {
            return magnesium;
        }
    }
}
