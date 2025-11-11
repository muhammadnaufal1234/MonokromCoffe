package com.example.monokromcoffe;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.splashscreen.SplashScreen;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class SplashActivity extends ComponentActivity {

    private static final int REQ_LOCATION = 1001;
    private FusedLocationProviderClient fused;
    private TextView tvGreeting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);   // tampilkan splash sistem
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);
        tvGreeting = findViewById(R.id.tvGreeting);
        fused = LocationServices.getFusedLocationProviderClient(this);

        // Mulai cek izin lokasi
        if (hasLocationPermission()) {
            resolveGreeting();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    REQ_LOCATION
            );
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void resolveGreeting() {
        // Coba lokasi terbaru; jika null, minta current location (Android 12+ ada getCurrentLocation)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            fallbackGreeting(); // jaga-jaga
            return;
        }

        fused.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) {
                setGreetingFromLocation(loc);
            } else {
                // Minta lokasi saat ini (lebih akurat), butuh Google Play Services terbaru
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                            .addOnSuccessListener(this::setGreetingFromLocation)
                            .addOnFailureListener(e -> fallbackGreeting());
                } else {
                    // Untuk versi lama, fallback saja agar splash tidak lama
                    fallbackGreeting();
                }
            }
        }).addOnFailureListener(e -> fallbackGreeting());
    }

    private void setGreetingFromLocation(Location location) {
        String countryCode = null;
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> list = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
            if (list != null && !list.isEmpty()) {
                countryCode = list.get(0).getCountryCode(); // "ID", "US", dll
            }
        } catch (IOException ignored) {
        }

        if (countryCode == null || countryCode.isEmpty()) {
            // Fallback ke Locale perangkat
            countryCode = Locale.getDefault().getCountry();
        }

        final String greeting = greetingForCountry(countryCode);
        tvGreeting.setText(greeting);

        // Tahan 600ms supaya user sempat melihat sapaan, lalu masuk app
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }, 600);
    }

    private void fallbackGreeting() {
        String countryCode = Locale.getDefault().getCountry();
        tvGreeting.setText(greetingForCountry(countryCode));
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }, 600);
    }

    private String greetingForCountry(String code) {
        if (code == null) return "Hello";
        switch (code.toUpperCase(Locale.US)) {
            case "ID": return "Halo";
            case "US": return "Hello";
            case "GB": return "Hello";
            case "MY": return "Halo";    // Anda bisa sesuaikan
            case "SG": return "Hello";
            case "JP": return "こんにちは";
            case "KR": return "안녕하세요";
            case "CN": return "你好";
            default:   return "Hello";   // default internasional
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            if (hasLocationPermission()) {
                resolveGreeting();
            } else {
                // Izin ditolak → pakai fallback
                fallbackGreeting();
            }
        }
    }
}
