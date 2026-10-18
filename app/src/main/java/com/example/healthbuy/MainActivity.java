package com.example.healthbuy;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements CameraFragment.OnScanListener, HistoryAdapter.OnItemInteractionListener {

    private static final int REQUEST_CODE_PERMISSIONS = 10;
    private static final String[] REQUIRED_PERMISSIONS = new String[]{Manifest.permission.CAMERA};

    private ViewPager2 viewPager;
    private BottomNavigationView bottomNavigation;
    private AppDatabase database;
    private ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        viewPager = findViewById(R.id.viewPager);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        database = AppDatabase.getDatabase(this);

        if (allPermissionsGranted()) {
            setupViewPager();
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS);
        }
        
        loadData();
    }

    private void setupViewPager() {
        viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case 0: return HistoryFragment.newInstance(false);
                    case 1: return new CameraFragment();
                    case 2: return HistoryFragment.newInstance(true);
                    default: return new CameraFragment();
                }
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                switch (position) {
                    case 0: bottomNavigation.setSelectedItemId(R.id.nav_history); break;
                    case 1: bottomNavigation.setSelectedItemId(R.id.nav_camera); break;
                    case 2: bottomNavigation.setSelectedItemId(R.id.nav_favorites); break;
                }
            }
        });

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_history) {
                viewPager.setCurrentItem(0);
            } else if (itemId == R.id.nav_camera) {
                viewPager.setCurrentItem(1);
            } else if (itemId == R.id.nav_favorites) {
                viewPager.setCurrentItem(2);
            }
            return true;
        });

        viewPager.setOffscreenPageLimit(2);
        viewPager.setCurrentItem(1, false);
        bottomNavigation.setSelectedItemId(R.id.nav_camera);
    }

    public void requestDataRefresh() {
        loadData();
    }

    private void loadData() {
        databaseExecutor.execute(() -> {
            List<ScanItem> recentScans = database.scanDao().getRecentScans();
            List<ScanItem> favorites = database.scanDao().getFavorites();
            runOnUiThread(() -> {
                updateFragments(recentScans, favorites);
            });
        });
    }

    private void updateFragments(List<ScanItem> historyScans, List<ScanItem> favoriteScans) {
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof HistoryFragment) {
                HistoryFragment hf = (HistoryFragment) fragment;
                if (hf.isFavoritesOnly()) {
                    hf.updateHistory(favoriteScans);
                } else {
                    hf.updateHistory(historyScans);
                }
            }
        }
    }

    @Override
    public void onProductScanned(ScanItem item) {
        databaseExecutor.execute(() -> {
            database.scanDao().upsertScan(item);
            loadData();
        });
    }

    @Override
    public void onFavoriteToggle(ScanItem item) {
        item.setFavorite(!item.isFavorite());
        databaseExecutor.execute(() -> {
            database.scanDao().update(item);
            loadData();
        });
    }

    @Override
    public void onDeleteItem(ScanItem item) {
        databaseExecutor.execute(() -> {
            database.scanDao().delete(item);
            loadData();
        });
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                setupViewPager();
            } else {
                Toast.makeText(this, "Permissions not granted.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        databaseExecutor.shutdown();
    }
}
