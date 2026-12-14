/* Projet : Gestion des incidents | Responsable initial : Mguadda Yassine */
package com.example.incidents;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


abstract class Ecran extends Activity {


    private static final String ROLE_ADMIN = "admin";

    private static final int MENU_NOTIFICATIONS = 9001;
    private static final int MENU_CREER_TECHNICIEN = 9002;
    private static final int MENU_GERER_TECHNICIENS = 9003;
    private static final int MENU_CARTE = 9004;


    interface Success<T> {
        void show(T data) throws Exception;
    }


    final ExecutorService executor = Executors.newSingleThreadExecutor();



    @Override
    protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        IncidentApi.configurer(this);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (role() == null && !isFinishing()) quitter();
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }


    void refresh() {
    }



    String role() {
        return IncidentApi.role();
    }

    boolean live() {
        return true;
    }


    void quitter() {
        IncidentApi.deconnexion();

        Intent connexion = new Intent(this, ConnexionActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(connexion);
        finish();
    }

    private boolean estAdmin() {
        return ROLE_ADMIN.equals(role());
    }



    Intent target(Class<?> ecran) {
        return new Intent(this, ecran)
                .putExtra("role", role())
                .putExtra("live", live());
    }

    void open(Class<?> ecran) {
        startActivity(target(ecran));
    }

    void detail(String id) {
        startActivity(target(DetailIncidentActivity.class).putExtra("id", id));
    }


    <T> void request(Callable<T> call, Success<T> success, Runnable failure) {
        executor.execute(() -> {
            try {
                T valeur = call.call();
                runOnUiThread(() -> traiterSucces(valeur, success, failure));
            } catch (Exception e) {
                runOnUiThread(() -> traiterEchec(failure));
            }
        });
    }

    private <T> void traiterSucces(T valeur, Success<T> success, Runnable failure) {
        if (ecranFerme()) return;

        try {
            success.show(valeur);
        } catch (Exception e) {
            failure.run();
        }
    }

    private void traiterEchec(Runnable failure) {
        if (ecranFerme()) return;

        // Sans rôle, la session n'est plus valide : retour à la connexion.
        if (IncidentApi.role() == null) {
            quitter();
        } else {
            failure.run();
        }
    }

    private boolean ecranFerme() {
        return isFinishing() || isDestroyed();
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.navigation, menu);

        menu.add(0, MENU_NOTIFICATIONS, 0, "Notifications");
        if (estAdmin()) {
            menu.add(0, MENU_CREER_TECHNICIEN, 1, "Créer un technicien");
            menu.add(0, MENU_GERER_TECHNICIENS, 2, "Gérer les techniciens");
        }
        menu.add(0, MENU_CARTE, 3, "Carte GPS");
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean rechargeable = this instanceof ListeActivity
                || this instanceof DetailIncidentActivity
                || this instanceof StatistiquesActivity
                || this instanceof CarteIncidentsActivity;

        menu.findItem(R.id.reload).setVisible(rechargeable);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.reload) {
            refresh();
        } else if (id == R.id.switch_space) {
            quitter();
        } else if (id == MENU_NOTIFICATIONS) {
            afficherNotifications();
        } else if (id == MENU_CREER_TECHNICIEN && estAdmin()) {
            creerTechnicien();
        } else if (id == MENU_GERER_TECHNICIENS && estAdmin()) {
            GestionTechniciens.afficher(this);
        } else if (id == MENU_CARTE) {
            ouvrirCarte();
        } else if (id == android.R.id.home) {
            finish();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void ouvrirCarte() {
        if (!(this instanceof CarteIncidentsActivity)) {
            open(CarteIncidentsActivity.class);
        }
    }



    private void afficherNotifications() {
        request(() -> new IncidentApi().notifications(),
                notifications -> evenements(notifications, "Notifications"),
                () -> message(R.string.failure));
    }


    void evenements(JSONArray evenements, String titre) {
        StringBuilder texte = new StringBuilder();
        for (int i = 0; i < evenements.length(); i++) {
            JSONObject evenement = evenements.optJSONObject(i);
            if (evenement == null) continue;

            texte.append(evenement.optString("description"))
                    .append(" — ")
                    .append(ListeActivity.etat(evenement))
                    .append("\n")
                    .append(evenement.optString("date"))
                    .append("\n\n");
        }

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setMessage(texte.length() == 0
                        ? "Aucun événement enregistré."
                        : texte.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void creerTechnicien() {
        EditText champEmail = creerChamp("Email du technicien",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText champMotDePasse = creerChamp("Mot de passe initial (12 caractères min.)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        LinearLayout formulaire = new LinearLayout(this);
        formulaire.setOrientation(LinearLayout.VERTICAL);
        formulaire.addView(champEmail);
        formulaire.addView(champMotDePasse);

        new AlertDialog.Builder(this)
                .setTitle("Créer un technicien")
                .setView(formulaire)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Créer", (dialog, which) -> enregistrerTechnicien(
                        champEmail.getText().toString().trim(),
                        champMotDePasse.getText().toString()))
                .show();
    }

    private EditText creerChamp(String indication, int typeSaisie) {
        EditText champ = new EditText(this);
        champ.setHint(indication);
        champ.setInputType(typeSaisie);
        return champ;
    }

    private void enregistrerTechnicien(String email, String motDePasse) {
        request(() -> {
                    new IncidentApi().creerTechnicien(email, motDePasse);
                    return true;
                },
                ok -> Toast.makeText(this, "Technicien créé", Toast.LENGTH_LONG).show(),
                () -> message(R.string.failure));
    }


    void click(int id, Runnable action) {
        findViewById(id).setOnClickListener(vue -> action.run());
    }

    void message(int id) {
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
    }
}