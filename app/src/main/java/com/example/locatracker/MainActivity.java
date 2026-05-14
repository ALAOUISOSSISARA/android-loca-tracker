package com.example.locatracker;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap gMap;
    private Marker activeMarker;
    private LocationManager locManager;
    private static final int PERM_REQUEST_CODE = 101;
    private static final float DEFAULT_ZOOM = 15.5f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        locManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        SupportMapFragment mapFragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.map_fragment);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        gMap = googleMap;

        // Vérifier si la permission est accordée
        boolean hasPermission = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (hasPermission) {
            demarrerLocalisation();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    PERM_REQUEST_CODE
            );
        }
    }

    private void demarrerLocalisation() {
        // Vérifier si GPS est activé
        boolean gpsActif = locManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        if (!gpsActif) {
            afficherDialogueGPS();
        }

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;

        // Écouter via NETWORK_PROVIDER
        locManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                2000,
                0,
                locationListener
        );

        // Écouter via GPS_PROVIDER
        locManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                2000,
                0,
                locationListener
        );
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            double lat = location.getLatitude();
            double lng = location.getLongitude();

            Toast.makeText(getApplicationContext(),
                    "Position : " + lat + ", " + lng,
                    Toast.LENGTH_SHORT).show();

            LatLng nouvellePosition = new LatLng(lat, lng);

            // Un seul marker qui se déplace
            if (activeMarker == null) {
                activeMarker = gMap.addMarker(
                        new MarkerOptions()
                                .position(nouvellePosition)
                                .title("Ma position")
                );
            } else {
                activeMarker.setPosition(nouvellePosition);
            }

            // Centrer la caméra avec animation
            gMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(nouvellePosition, DEFAULT_ZOOM)
            );
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            afficherDialogueGPS();
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            Toast.makeText(getApplicationContext(),
                    "Localisation activée", Toast.LENGTH_SHORT).show();
        }
    };

    private void afficherDialogueGPS() {
        new AlertDialog.Builder(this)
                .setMessage("Le GPS est désactivé. Voulez-vous l'activer ?")
                .setCancelable(false)
                .setPositiveButton("Oui", (dialog, id) ->
                        startActivity(new Intent(
                                android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                )
                .setNegativeButton("Non", (dialog, id) -> dialog.cancel())
                .create()
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERM_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this,
                        "Permission accordée ✓", Toast.LENGTH_SHORT).show();
                demarrerLocalisation();
            } else {
                Toast.makeText(this,
                        "Permission refusée ✗", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Arrêter les mises à jour pour économiser la batterie
        locManager.removeUpdates(locationListener);
    }
}