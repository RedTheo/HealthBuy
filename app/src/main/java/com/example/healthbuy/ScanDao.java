package com.example.healthbuy;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ScanDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(ScanItem item);

    @Update
    void update(ScanItem item);

    @Delete
    void delete(ScanItem item);

    @Query("SELECT * FROM scan_history WHERE barcode = :barcode LIMIT 1")
    ScanItem getByBarcode(String barcode);

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 30")
    List<ScanItem> getRecentScans();

    @Query("SELECT * FROM scan_history WHERE isFavorite = 1 ORDER BY timestamp DESC")
    List<ScanItem> getFavorites();

    @Query("DELETE FROM scan_history WHERE id NOT IN (SELECT id FROM scan_history ORDER BY timestamp DESC LIMIT 30) AND isFavorite = 0")
    void deleteOldScans();

    @Transaction
    default ScanItem upsertScan(ScanItem item) {
        ScanItem existing = getByBarcode(item.getBarcode());
        if (existing != null) {
            // Preserve favorite status and ID
            item.setFavorite(existing.isFavorite());
            item.setId(existing.getId());
            
            // Update fields from the new scan
            existing.setTimestamp(item.getTimestamp());
            existing.setProductName(item.getProductName());
            existing.setBrand(item.getBrand());
            existing.setNutriScore(item.getNutriScore());
            existing.setEcoScore(item.getEcoScore());
            existing.setImageUrl(item.getImageUrl());
            existing.setCalories(item.getCalories());
            existing.setProteins(item.getProteins());
            existing.setFat(item.getFat());
            existing.setSugar(item.getSugar());
            existing.setSodium(item.getSodium());
            existing.setCalcium(item.getCalcium());
            existing.setMagnesium(item.getMagnesium());
            
            update(existing);
            deleteOldScans();
            return existing;
        } else {
            long id = insert(item);
            item.setId((int) id);
            deleteOldScans();
            return item;
        }
    }
}
