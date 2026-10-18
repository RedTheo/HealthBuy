package com.example.healthbuy;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private List<ScanItem> items = new ArrayList<>();
    private Set<Integer> expandedPositions = new HashSet<>();
    private OnItemInteractionListener interactionListener;
    private boolean isFavoritesMode = false;

    public interface OnItemInteractionListener {
        void onFavoriteToggle(ScanItem item);
        void onDeleteItem(ScanItem item);
    }

    public void setItems(List<ScanItem> items, boolean isFavoritesMode) {
        this.items = items;
        this.isFavoritesMode = isFavoritesMode;
        notifyDataSetChanged();
    }

    public void setOnItemInteractionListener(OnItemInteractionListener listener) {
        this.interactionListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScanItem item = items.get(position);
        holder.nameTv.setText(item.getProductName());
        holder.brandTv.setText(item.getBrand());
        
        // Nutri-Score
        String nutriScore = item.getNutriScore();
        if (nutriScore != null && !nutriScore.isEmpty() && !nutriScore.equalsIgnoreCase("unknown")) {
            if (nutriScore.equalsIgnoreCase("not-applicable")) {
                holder.nutriScoreTv.setText("N/A");
                holder.nutriScoreTv.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.darker_gray));
            } else {
                holder.nutriScoreTv.setText(nutriScore.toUpperCase());
                holder.nutriScoreTv.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), getScoreColor(nutriScore)));
            }
        } else {
            holder.nutriScoreTv.setText("");
        }

        // Eco-Score
        String ecoScore = item.getEcoScore();
        if (ecoScore != null && !ecoScore.isEmpty() && !ecoScore.equalsIgnoreCase("unknown")) {
            if (ecoScore.equalsIgnoreCase("not-applicable")) {
                holder.ecoScoreTv.setText("🌿N/A");
                holder.ecoScoreTv.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.darker_gray));
            } else {
                holder.ecoScoreTv.setText("🌿" + ecoScore.toUpperCase());
                holder.ecoScoreTv.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), getScoreColor(ecoScore)));
            }
            holder.ecoScoreTv.setVisibility(View.VISIBLE);
        } else {
            holder.ecoScoreTv.setVisibility(View.GONE);
        }

        // Action button (Star or Trash)
        if (isFavoritesMode) {
            holder.actionBtn.setImageResource(android.R.drawable.ic_menu_delete);
            holder.actionBtn.setOnClickListener(v -> {
                showDeleteConfirmation(holder.itemView.getContext(), item);
            });
        } else {
            holder.actionBtn.setImageResource(item.isFavorite() ? 
                    android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
            holder.actionBtn.setOnClickListener(v -> {
                if (interactionListener != null) {
                    interactionListener.onFavoriteToggle(item);
                }
            });
        }

        // Expansion logic
        final boolean isExpanded = expandedPositions.contains(position);
        holder.detailsContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
        holder.itemView.setActivated(isExpanded);

        if (isExpanded) {
            boolean hasInfo = false;
            hasInfo |= updateDetailTv(holder.caloriesTv, "Calories: %.1f kcal", item.getCalories(), 1);
            hasInfo |= updateDetailTv(holder.proteinsTv, "Proteins: %.1fg", item.getProteins(), 1);
            hasInfo |= updateDetailTv(holder.fatTv, "Fat: %.1fg", item.getFat(), 1);
            hasInfo |= updateDetailTv(holder.sugarTv, "Sugar: %.1fg", item.getSugar(), 1);
            hasInfo |= updateDetailTv(holder.sodiumTv, "Sodium: %.1fmg", item.getSodium(), 1000);
            hasInfo |= updateDetailTv(holder.calciumTv, "Calcium: %.1fmg", item.getCalcium(), 1000);
            hasInfo |= updateDetailTv(holder.magnesiumTv, "Magnesium: %.1fmg", item.getMagnesium(), 1000);
            
            holder.noInfoTv.setVisibility(hasInfo ? View.GONE : View.VISIBLE);

            // Load product image if URL exists
            if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
                holder.productImageView.setVisibility(View.VISIBLE);
                Glide.with(holder.itemView.getContext())
                        .load(item.getImageUrl())
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_report_image)
                        .into(holder.productImageView);
                
                holder.productImageView.setOnClickListener(v -> showImagePreview(item.getImageUrl(), holder.itemView.getContext()));
            } else {
                holder.productImageView.setVisibility(View.GONE);
                holder.productImageView.setOnClickListener(null);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (expandedPositions.contains(position)) {
                expandedPositions.remove(position);
            } else {
                expandedPositions.add(position);
            }
            notifyItemChanged(position);
        });
    }

    private void showDeleteConfirmation(Context context, ScanItem item) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Favorite")
                .setMessage("Are you sure you want to remove this item from your favorites?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (interactionListener != null) {
                        interactionListener.onDeleteItem(item);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private int getScoreColor(String score) {
        if (score == null) return android.R.color.darker_gray;
        switch (score.toLowerCase()) {
            case "a":
            case "a+": return R.color.nutriscore_a;
            case "b": return R.color.nutriscore_b;
            case "c": return R.color.nutriscore_c;
            case "d": return R.color.nutriscore_d;
            case "e":
            case "f": return R.color.nutriscore_e;
            default: return android.R.color.darker_gray;
        }
    }

    private void showImagePreview(String imageUrl, Context context) {
        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_image_preview);
        
        ImageView previewIv = dialog.findViewById(R.id.preview_image);
        ImageButton closeBtn = dialog.findViewById(R.id.close_button);
        
        Glide.with(context)
                .load(imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(previewIv);
        
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        previewIv.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }

    private boolean updateDetailTv(TextView tv, String format, double value, double multiplier) {
        if (value > 0) {
            tv.setText(String.format(Locale.getDefault(), format, value * multiplier));
            tv.setVisibility(View.VISIBLE);
            return true;
        } else {
            tv.setVisibility(View.GONE);
            return false;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameTv, brandTv, nutriScoreTv, ecoScoreTv;
        ImageButton actionBtn;
        View detailsContainer;
        TextView noInfoTv, caloriesTv, proteinsTv, fatTv, sugarTv, sodiumTv, calciumTv, magnesiumTv;
        ImageView productImageView;

        ViewHolder(View itemView) {
            super(itemView);
            nutriScoreTv = itemView.findViewById(R.id.history_nutriscore);
            ecoScoreTv = itemView.findViewById(R.id.history_ecoscore);
            nameTv = itemView.findViewById(R.id.history_product_name);
            brandTv = itemView.findViewById(R.id.history_product_brand);
            actionBtn = itemView.findViewById(R.id.history_favorite_btn);
            detailsContainer = itemView.findViewById(R.id.history_details_container);
            noInfoTv = itemView.findViewById(R.id.history_no_info);
            caloriesTv = itemView.findViewById(R.id.history_calories);
            proteinsTv = itemView.findViewById(R.id.history_proteins);
            fatTv = itemView.findViewById(R.id.history_fat);
            sugarTv = itemView.findViewById(R.id.history_sugar);
            sodiumTv = itemView.findViewById(R.id.history_sodium);
            calciumTv = itemView.findViewById(R.id.history_calcium);
            magnesiumTv = itemView.findViewById(R.id.history_magnesium);
            productImageView = itemView.findViewById(R.id.history_product_image);
        }
    }
}
