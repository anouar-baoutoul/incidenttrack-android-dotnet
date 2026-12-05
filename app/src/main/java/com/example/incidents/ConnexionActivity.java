/* Projet : Gestion des incidents | Responsable initial : Talibi Adam */
package com.example.incidents;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConnexionActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        IncidentApi.configurer(this);
        setContentView(R.layout.activity_connexion);
        if (getActionBar() != null) getActionBar().hide();
        bind(R.id.citizen, "citoyen", MainActivity.class);
        bind(R.id.manager, "admin", AdministrationActivity.class);
        bind(R.id.technician, "tech", InterventionsActivity.class);
        findViewById(R.id.server_settings).setOnClickListener(v -> settings());
    }

    private void bind(int id, String role, Class<?> activity) {
        findViewById(id).setOnClickListener(v -> startActivity(new Intent(this, activity)
                .putExtra("role", role).putExtra("live", true)));
    }

    private void settings() {
        int pad = (int)(24 * getResources().getDisplayMetrics().density + .5f);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(pad, pad / 2, pad, 0);
        TextView label = new TextView(this);
        label.setText("Adresse du serveur (API ASP.NET Core)");
        form.addView(label);
        EditText address = new EditText(this);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setSingleLine(true);
        address.setText(IncidentApi.adresse());
        address.setId(android.view.View.generateViewId());
        label.setLabelFor(address.getId());
        address.setContentDescription("Adresse du serveur");
        form.addView(address, new LinearLayout.LayoutParams(-1, -2));
        TextView status = new TextView(this);
        status.setText("Émulateur Android : http://10.0.2.2:5081");
        form.addView(status);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Paramètres du serveur")
                .setView(form)
                .setNegativeButton("Annuler", null)
                .setNeutralButton("Tester", null)
                .setPositiveButton("Enregistrer", null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                IncidentApi.enregistrer(this, address.getText().toString());
                Toast.makeText(this, "Configuration enregistrée", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (IllegalArgumentException e) { address.setError(e.getMessage()); }
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            final String url;
            try { url = IncidentApi.normaliser(address.getText().toString()); }
            catch (IllegalArgumentException e) { address.setError(e.getMessage()); return; }
            status.setText("Test de connexion en cours…");
            address.setEnabled(false);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            executor.execute(() -> {
                String message;
                boolean ok;
                try {
                    int n = new IncidentApi(url).lister().length();
                    message = "Serveur accessible : " + n + " incident(s).";
                    ok = true;
                } catch (Exception e) {
                    message = "Connexion impossible. Vérifiez l’adresse et le serveur.";
                    ok = false;
                }
                final String result = message;
                final boolean success = ok;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !dialog.isShowing()) return;
                    status.setText(result);
                    status.setTextColor(android.graphics.Color.parseColor(success ? "#047857" : "#B91C1C"));
                    address.setEnabled(true);
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                });
            });
        });
    }

    @Override protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
