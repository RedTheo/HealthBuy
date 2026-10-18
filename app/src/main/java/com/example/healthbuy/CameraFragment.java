package com.example.healthbuy;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.Image;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.camera.view.transform.CoordinateTransform;
import androidx.camera.view.transform.ImageProxyTransformFactory;
import androidx.camera.view.transform.OutputTransform;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CameraFragment extends Fragment {

    private static final String TAG = "CameraFragment";

    private PreviewView previewView;
    private ExecutorService cameraExecutor;
    private BarcodeScanner barcodeScanner;
    private OpenFoodFactsApi apiService;
    private AppDatabase database;
    private ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    private CardView productCard;
    private TextView productNameTv;
    private TextView productBrandTv;
    private TextView productNutriScoreTv;
    private TextView productEcoScoreTv;
    private ImageButton favoriteBtn;
    private View productSeparator;
    private TextView productNoInfoTv;
    private TextView productCaloriesTv;
    private TextView productProteinsTv;
    private TextView productFatTv;
    private TextView productSugarTv;
    private TextView productSodiumTv;
    private TextView productCalciumTv;
    private TextView productMagnesiumTv;

    private Rect lastBarcodeRect;
    private long lastFetchTime = 0;
    private long lastCloseTime = 0;
    private long lastBarcodeSeenTime = 0;
    private String lastBarcodeValue = "";
    private boolean isFetching = false;
    private ScanItem currentItem;

    private OnScanListener scanListener;

    public interface OnScanListener {
        void onProductScanned(ScanItem item);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnScanListener) {
            scanListener = (OnScanListener) context;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_camera, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        previewView = view.findViewById(R.id.previewView);
        productCard = view.findViewById(R.id.product_card);
        productNameTv = view.findViewById(R.id.product_name);
        productBrandTv = view.findViewById(R.id.product_brand);
        productNutriScoreTv = view.findViewById(R.id.product_nutriscore);
        productEcoScoreTv = view.findViewById(R.id.product_ecoscore);
        favoriteBtn = view.findViewById(R.id.product_favorite_btn);
        productSeparator = view.findViewById(R.id.product_separator);
        productNoInfoTv = view.findViewById(R.id.product_no_info);
        productCaloriesTv = view.findViewById(R.id.product_calories);
        productProteinsTv = view.findViewById(R.id.product_proteins);
        productFatTv = view.findViewById(R.id.product_fat);
        productSugarTv = view.findViewById(R.id.product_sugar);
        productSodiumTv = view.findViewById(R.id.product_sodium);
        productCalciumTv = view.findViewById(R.id.product_calcium);
        productMagnesiumTv = view.findViewById(R.id.product_magnesium);

        cameraExecutor = Executors.newSingleThreadExecutor();
        database = AppDatabase.getDatabase(requireContext());

        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build();
        barcodeScanner = BarcodeScanning.getClient(options);
        apiService = ApiClient.getClient().create(OpenFoodFactsApi.class);

        favoriteBtn.setOnClickListener(v -> {
            if (currentItem != null && getActivity() instanceof HistoryAdapter.OnItemInteractionListener) {
                ((HistoryAdapter.OnItemInteractionListener) getActivity()).onFavoriteToggle(currentItem);
                updateFavoriteIcon();
            }
        });

        startCamera();
    }

    private void updateFavoriteIcon() {
        if (currentItem != null) {
            favoriteBtn.setImageResource(currentItem.isFavorite() ? 
                    android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
        }
    }

    private void startCamera() {
        Context context = getContext();
        if (context == null) return;
        
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(context);
        cameraProviderFuture.addListener(() -> {
            try {
                if (!isAdded()) return;
                
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                imageAnalysis.setAnalyzer(cameraExecutor, this::processImageProxy);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(getViewLifecycleOwner(), CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis);
            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Use case binding failed", e);
            }
        }, ContextCompat.getMainExecutor(context));
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void processImageProxy(ImageProxy imageProxy) {
        Image mediaImage = imageProxy.getImage();
        if (mediaImage != null) {
            InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
            barcodeScanner.process(image)
                    .addOnSuccessListener(barcodes -> onBarcodesDetected(barcodes, imageProxy))
                    .addOnFailureListener(e -> Log.e(TAG, "Barcode scanning failed", e))
                    .addOnCompleteListener(task -> imageProxy.close());
        } else {
            imageProxy.close();
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void onBarcodesDetected(List<Barcode> barcodes, ImageProxy imageProxy) {
        if (!isAdded()) return;
        
        long currentTime = System.currentTimeMillis();
        if (barcodes.isEmpty()) {
            if (productCard != null && productCard.getVisibility() == View.VISIBLE && (currentTime - lastBarcodeSeenTime > 500)) {
                getActivity().runOnUiThread(() -> {
                    if (productCard != null) {
                        productCard.setVisibility(View.GONE);
                    }
                    lastCloseTime = currentTime;
                });
            }
            return;
        }

        if (currentTime - lastCloseTime < 1500) return;

        lastBarcodeSeenTime = currentTime;
        Barcode barcode = barcodes.get(0);
        lastBarcodeRect = barcode.getBoundingBox();
        String rawValue = barcode.getRawValue();

        ImageProxyTransformFactory factory = new ImageProxyTransformFactory();
        factory.setUsingRotationDegrees(true);
        OutputTransform source = factory.getOutputTransform(imageProxy);

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> updateCardPosition(source));
        }

        if (rawValue != null) {
            if (!rawValue.equals(lastBarcodeValue) || (currentTime - lastFetchTime > 500)) {
                fetchProductData(rawValue);
                lastBarcodeValue = rawValue;
                lastFetchTime = currentTime;
            }
        }
    }

    private void fetchProductData(String barcode) {
        if (isFetching || apiService == null) return;
        isFetching = true;

        apiService.getProduct(barcode).enqueue(new Callback<ProductResponse>() {
            @Override
            public void onResponse(@NonNull Call<ProductResponse> call, @NonNull Response<ProductResponse> response) {
                isFetching = false;
                if (!isAdded() || getActivity() == null) return;
                
                if (response.isSuccessful() && response.body() != null) {
                    if (response.body().getStatus() == 1) {
                        ProductResponse.Product product = response.body().getProduct();
                        String name = product.getProductName();
                        
                        if (name != null && !name.isEmpty()) {
                            ProductResponse.Nutriments n = product.getNutriments();
                            ScanItem newItem = new ScanItem(
                                barcode, 
                                product.getProductName(), 
                                product.getBrands(), 
                                product.getNutriScore(), 
                                System.currentTimeMillis(),
                                n != null ? n.getEnergyKcal() : 0,
                                n != null ? n.getProteins() : 0,
                                n != null ? n.getFat() : 0
                            );
                            newItem.setEcoScore(product.getEcoScore());
                            newItem.setImageUrl(product.getImageUrl());
                            if (n != null) {
                                newItem.setSugar(n.getSugars());
                                newItem.setSodium(n.getSodium());
                                newItem.setCalcium(n.getCalcium());
                                newItem.setMagnesium(n.getMagnesium());
                            }

                            // Check database for existing favorite status
                            databaseExecutor.execute(() -> {
                                ScanItem existing = database.scanDao().getByBarcode(barcode);
                                if (existing != null) {
                                    newItem.setFavorite(existing.isFavorite());
                                    newItem.setId(existing.getId());
                                }
                                
                                if (isAdded()) {
                                    getActivity().runOnUiThread(() -> {
                                        currentItem = newItem;
                                        displayProductAR(product);
                                        updateFavoriteIcon();
                                        
                                        if (scanListener != null) {
                                            scanListener.onProductScanned(currentItem);
                                        }
                                    });
                                }
                            });
                        } else {
                            getActivity().runOnUiThread(() -> displayNotAFoodProduct());
                        }
                    } else {
                        getActivity().runOnUiThread(() -> displayNotAFoodProduct());
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ProductResponse> call, @NonNull Throwable t) {
                isFetching = false;
            }
        });
    }

    private void displayNotAFoodProduct() {
        if (productNameTv == null) return;
        productNameTv.setText("Not a food product!");
        productBrandTv.setVisibility(View.GONE);
        productNutriScoreTv.setVisibility(View.GONE);
        productEcoScoreTv.setVisibility(View.GONE);
        favoriteBtn.setVisibility(View.GONE);
        productSeparator.setVisibility(View.GONE);
        productNoInfoTv.setVisibility(View.GONE);
        productCaloriesTv.setVisibility(View.GONE);
        productProteinsTv.setVisibility(View.GONE);
        productFatTv.setVisibility(View.GONE);
        productSugarTv.setVisibility(View.GONE);
        productSodiumTv.setVisibility(View.GONE);
        productCalciumTv.setVisibility(View.GONE);
        productMagnesiumTv.setVisibility(View.GONE);
        productCard.setVisibility(View.VISIBLE);
    }

    private void displayProductAR(ProductResponse.Product product) {
        if (productNameTv == null) return;
        
        String name = product.getProductName();
        if (name == null || name.isEmpty()) {
            displayNotAFoodProduct();
            return;
        }

        productNameTv.setText(name);
        productNameTv.setVisibility(View.VISIBLE);

        String brands = product.getBrands();
        productBrandTv.setText(brands);
        productBrandTv.setVisibility(brands != null && !brands.isEmpty() ? View.VISIBLE : View.GONE);
        favoriteBtn.setVisibility(View.VISIBLE);

        // Nutri-Score
        String nutriScore = product.getNutriScore();
        if (nutriScore != null && !nutriScore.isEmpty() && !nutriScore.equalsIgnoreCase("unknown")) {
            if (nutriScore.equalsIgnoreCase("not-applicable")) {
                productNutriScoreTv.setText("Nutri-Score: N/A");
                productNutriScoreTv.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray));
            } else {
                productNutriScoreTv.setText("Nutri-Score: " + nutriScore.toUpperCase());
                productNutriScoreTv.setTextColor(ContextCompat.getColor(requireContext(), getScoreColorRes(nutriScore)));
            }
            productNutriScoreTv.setVisibility(View.VISIBLE);
        } else {
            productNutriScoreTv.setVisibility(View.GONE);
        }

        // Eco-Score
        String ecoScore = product.getEcoScore();
        if (ecoScore != null && !ecoScore.isEmpty() && !ecoScore.equalsIgnoreCase("unknown")) {
            if (ecoScore.equalsIgnoreCase("not-applicable")) {
                productEcoScoreTv.setText("🌿 Eco-Score: N/A");
                productEcoScoreTv.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray));
            } else {
                productEcoScoreTv.setText("🌿 Eco-Score: " + ecoScore.toUpperCase());
                productEcoScoreTv.setTextColor(ContextCompat.getColor(requireContext(), getScoreColorRes(ecoScore)));
            }
            productEcoScoreTv.setVisibility(View.VISIBLE);
        } else {
            productEcoScoreTv.setVisibility(View.GONE);
        }

        ProductResponse.Nutriments n = product.getNutriments();
        boolean hasInfo = false;
        if (n != null) {
            hasInfo |= updateNutrimentView(productCaloriesTv, "Calories: %.1f kcal", n.getEnergyKcal());
            hasInfo |= updateNutrimentView(productProteinsTv, "Proteins: %.1fg", n.getProteins());
            hasInfo |= updateNutrimentView(productFatTv, "Fat: %.1fg", n.getFat());
            hasInfo |= updateNutrimentView(productSugarTv, "Sugar: %.1fg", n.getSugars());
            hasInfo |= updateNutrimentView(productSodiumTv, "Sodium: %.1fmg", n.getSodium() * 1000);
            hasInfo |= updateNutrimentView(productCalciumTv, "Calcium: %.1fmg", n.getCalcium() * 1000);
            hasInfo |= updateNutrimentView(productMagnesiumTv, "Magnesium: %.1fmg", n.getMagnesium() * 1000);
        } else {
            productCaloriesTv.setVisibility(View.GONE);
            productProteinsTv.setVisibility(View.GONE);
            productFatTv.setVisibility(View.GONE);
            productSugarTv.setVisibility(View.GONE);
            productSodiumTv.setVisibility(View.GONE);
            productCalciumTv.setVisibility(View.GONE);
            productMagnesiumTv.setVisibility(View.GONE);
        }
        
        productSeparator.setVisibility(View.VISIBLE);
        productNoInfoTv.setVisibility(hasInfo ? View.GONE : View.VISIBLE);
        
        productCard.setVisibility(View.VISIBLE);
    }

    private int getScoreColorRes(String score) {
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

    private boolean updateNutrimentView(TextView tv, String format, double value) {
        if (tv == null) return false;
        if (value > 0) {
            tv.setText(String.format(Locale.getDefault(), format, value));
            tv.setVisibility(View.VISIBLE);
            return true;
        } else {
            tv.setVisibility(View.GONE);
            return false;
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void updateCardPosition(OutputTransform source) {
        if (lastBarcodeRect == null || productCard == null || productCard.getVisibility() != View.VISIBLE) return;
        OutputTransform target = previewView.getOutputTransform();
        if (target == null) return;
        CoordinateTransform transform = new CoordinateTransform(source, target);
        RectF barcodeRectOnScreen = new RectF(lastBarcodeRect);
        transform.mapRect(barcodeRectOnScreen);
        productCard.post(() -> {
            if (productCard != null) {
                productCard.setX(barcodeRectOnScreen.centerX() - (productCard.getWidth() / 2f));
                productCard.setY(barcodeRectOnScreen.top - productCard.getHeight() - 60);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
        if (databaseExecutor != null) {
            databaseExecutor.shutdown();
        }
        if (barcodeScanner != null) {
            barcodeScanner.close();
        }
    }
}
