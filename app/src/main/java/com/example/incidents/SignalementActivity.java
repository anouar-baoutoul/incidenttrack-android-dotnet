/* Projet : Gestion des incidents | Responsable initial : Baoutoul Anouar */
package com.example.incidents;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.view.View;
import android.widget.*;
import java.io.File;

public class SignalementActivity extends Ecran {

    private EditText description, lieu;
    private String photoPath;
    private boolean pending;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_signalement);

        description = findViewById(R.id.description);
        lieu = findViewById(R.id.location);

        if (b != null) {
            photoPath = b.getString("photoPath");
            preview();
        }

        click(R.id.photo, () -> pick(false));
        click(R.id.camera, () -> pick(true));
        click(R.id.gps, this::gps);
        click(R.id.send, this::confirm);

        ((TextView) findViewById(R.id.info)).setText(R.string.source_live);
    }

    private void pick(boolean camera) {
        if (pending) {
            return;
        }
        try {
            if (camera) {
                PhotoIncident.camera(this, 2);
            } else {
                PhotoIncident.choisir(this, 1);
            }
        } catch (Exception e) {
            message(R.string.photo_error);
        }
    }

    private void preview() {
        if (photoPath == null) {
            return;
        }
        ImageView v = findViewById(R.id.preview);
        v.setImageURI(android.net.Uri.fromFile(new File(photoPath)));
        v.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || (req != 1 && req != 2)) {
            return;
        }

        pending = true;
        findViewById(R.id.send).setEnabled(false);

        request(
                () -> PhotoIncident.stocker(this, PhotoIncident.encoder(this, data)),
                p -> {
                    pending = false;
                    findViewById(R.id.send).setEnabled(true);
                    if (photoPath != null) {
                        new File(photoPath).delete();
                    }
                    photoPath = p;
                    preview();
                },
                () -> {
                    pending = false;
                    findViewById(R.id.send).setEnabled(true);
                    message(R.string.photo_error);
                }
        );
    }

    private void gps() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                            android.Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    3
            );
            return;
        }

        LocationManager m = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;

        for (String provider : m.getProviders(true)) {
            try {
                Location p = m.getLastKnownLocation(provider);
                if (p != null && (best == null || p.getTime() > best.getTime())) {
                    best = p;
                }
            } catch (SecurityException ignored) {
            }
        }

        if (best == null) {
            message(R.string.no_gps);
            return;
        }

        lieu.setText(best.getLatitude() + ", " + best.getLongitude());
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        super.onRequestPermissionsResult(req, p, g);
        if (req == 3 && g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) {
            gps();
        } else {
            message(R.string.no_gps);
        }
    }

    private void confirm() {
        if (pending) {
            return;
        }

        String d = description.getText().toString().trim(), l = lieu.getText().toString().trim();

        if (d.isEmpty()) {
            description.setError(getString(R.string.required));
            return;
        }
        if (l.isEmpty()) {
            lieu.setError(getString(R.string.required));
            return;
        }

        String c = ((Spinner) findViewById(R.id.category)).getSelectedItem().toString(), u = ((Spinner) findViewById(R.id.priority)).getSelectedItem().toString();

        new AlertDialog.Builder(this)
                .setMessage(R.string.confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.send, (dialog, w) -> {
                    pending = true;
                    findViewById(R.id.send).setEnabled(false);
                    setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED);

                    final String path = photoPath;

                    request(
                            () -> new IncidentApi().creer(d, l, c, u, PhotoIncident.lire(path)),
                            r -> {
                                if (path != null) {
                                    new File(path).delete();
                                }
                                message(R.string.saved);
                                finish();
                            },
                            () -> {
                                pending = false;
                                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                                findViewById(R.id.send).setEnabled(true);
                                message(R.string.failure);
                            }
                    );
                })
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putString("photoPath", photoPath);
    }
}