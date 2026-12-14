/* Projet : Gestion des incidents | Responsable initial : Talibi Adam */
package com.example.incidents;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.concurrent.Callable;


public class DetailIncidentActivity extends Ecran {


    private static final String ROLE_ADMIN = "admin";
    private static final String ROLE_TECHNICIEN = "tech";

    private static final String ETAT_SIGNALE = "Signalé";
    private static final String ETAT_VALIDE = "Validé";
    private static final String ETAT_REFUSE = "Refusé";
    private static final String ETAT_ASSIGNE = "Assigné";
    private static final String ETAT_EN_COURS = "En cours";
    private static final String ETAT_A_VALIDER = "À valider";
    private static final String ETAT_RESOLU = "Résolu";

    /** Codes de requête : galerie = type de photo, caméra = type + décalage. */
    private static final int PHOTO_AVANT = 1;
    private static final int PHOTO_APRES = 2;
    private static final int DECALAGE_CAMERA = 10;

    private static final int LONGUEUR_MAX_COMMENTAIRE = 1000;
    private static final int HAUTEUR_MAX_IMAGE_DP = 260;


    private LinearLayout actions;
    private TextView info;
    private EditText champCommentaire;

    // Données
    private String incidentId;
    private JSONObject incident;
    private JSONObject preuves;


    private boolean pending;
    private String cheminPhotoApres;
    private String commentaire = "";


    @Override
    protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        setContentView(R.layout.activity_detail_incident);

        actions = findViewById(R.id.actions);
        info = findViewById(R.id.info);
        click(R.id.back, this::finish);
        incidentId = getIntent().getStringExtra("id");

        if (savedState != null) {
            cheminPhotoApres = savedState.getString("afterPath");
            commentaire = savedState.getString("commentaire", "");
        }
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        memoriserCommentaire();
        state.putString("afterPath", cheminPhotoApres);
        state.putString("commentaire", commentaire);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || pending) return;

        int type = requestCode > DECALAGE_CAMERA ? requestCode - DECALAGE_CAMERA : requestCode;
        if (type != PHOTO_AVANT && type != PHOTO_APRES) return;

        enregistrerPhoto(type, data);
    }



    @Override
    void refresh() {
        if (pending) return;
        verrouillerEcran();
        info.setText(R.string.loading);

        request(() -> {
            IncidentApi api = new IncidentApi();
            return new JSONObject()
                    .put("incident", api.lire(incidentId))
                    .put("preuves", api.preuves(incidentId));
        }, resultat -> {
            pending = false;
            incident = resultat.getJSONObject("incident");
            preuves = resultat.getJSONObject("preuves");
            afficherEcran();
        }, () -> {
            pending = false;
            info.setText(R.string.failure);
        });
    }



    private void afficherEcran() {
        actions.removeAllViews();
        champCommentaire = null;

        String etat = ListeActivity.etat(incident);
        afficherResume(etat);
        ajouterImage("Photo du citoyen", preuve("photoCitoyen"));
        ajouterBouton("Historique du signalement", this::ouvrirHistorique);

        boolean estAdmin = ROLE_ADMIN.equals(role());
        boolean estTechnicien = ROLE_TECHNICIEN.equals(role());

        if (estAdmin || estTechnicien) afficherPreuves(etat);
        if (estAdmin) afficherActionsAdmin(etat);
        if (estTechnicien) afficherActionsTechnicien(etat);
    }

    private void afficherResume(String etat) {
        info.setText(incident.optString("description") + "\n"
                + incident.optString("localisation") + "\n\n"
                + etat + " · " + incident.optString("categorie", "")
                + " · " + incident.optString("urgence", ""));
    }

    private void afficherPreuves(String etat) {
        ajouterImage("Photo avant", preuve("photoAvant"));

        if (ETAT_A_VALIDER.equals(etat) || ETAT_RESOLU.equals(etat)) {
            ajouterImage("Photo après", preuve("photoApres"));

            String texte = preuve("commentaire");
            if (texte != null) ajouterTexte("Commentaire : " + texte);
        }
    }

    private void afficherActionsAdmin(String etat) {
        if (ETAT_SIGNALE.equals(etat)) {
            ajouterBoutonEtat("Valider le signalement", ETAT_VALIDE);
            ajouterBoutonEtat("Refuser le signalement", ETAT_REFUSE);
        }

        boolean affectable = ETAT_VALIDE.equals(etat)
                || ETAT_ASSIGNE.equals(etat)
                || ETAT_EN_COURS.equals(etat);
        if (affectable && !incident.optBoolean("affecte")) {
            ajouterBouton("Affecter un technicien", this::affecter);
        }

        if (ETAT_A_VALIDER.equals(etat)
                && preuve("photoAvant") != null
                && preuve("photoApres") != null) {
            ajouterBouton("Valider la résolution",
                    () -> confirmerResolution("Confirmer la réparation ?", true));
            ajouterBouton("Retourner au technicien",
                    () -> confirmerResolution("Retourner cette intervention ?", false));
        }
    }

    private void afficherActionsTechnicien(String etat) {
        if (ETAT_A_VALIDER.equals(etat)) {
            ajouterTexte("Dossier envoyé. En attente de validation administrateur.");
            return;
        }

        boolean assigne = ETAT_ASSIGNE.equals(etat);
        boolean enCours = ETAT_EN_COURS.equals(etat);
        if (!assigne && !enCours) return;

        boolean photoAvantPresente = preuve("photoAvant") != null;

        if (assigne || !photoAvantPresente) {
            ajouterTexte("Preuve avant réparation");
            ajouterBouton("Photo avant", () -> choisirPhoto(PHOTO_AVANT));
        }
        if (assigne && photoAvantPresente) {
            ajouterBoutonEtat("Démarrer l'intervention", ETAT_EN_COURS);
        }
        if (enCours) {
            afficherFormulaireFin();
        }
    }

    private void afficherFormulaireFin() {
        ajouterTexte("Preuve après réparation");
        ajouterBouton("Photo après", () -> choisirPhoto(PHOTO_APRES));
        ajouterApercuPhotoApres();
        ajouterChampCommentaire();
        ajouterBouton("Envoyer pour validation", this::envoyerPourValidation);
    }



    private void ouvrirHistorique() {
        request(() -> new IncidentApi().historique(incidentId),
                historique -> evenements(historique, "Historique"),
                () -> message(R.string.failure));
    }


    private void affecter() {
        request(() -> new IncidentApi().techniciens(),
                techniciens -> choisirTechnicien(techniciens),
                () -> message(R.string.failure));
    }

    private void choisirTechnicien(JSONArray techniciens) throws JSONException {
        if (techniciens.length() == 0) {
            new AlertDialog.Builder(this)
                    .setMessage("Créez d’abord un compte technicien dans le menu administrateur.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String[] emails = new String[techniciens.length()];
        String[] ids = new String[techniciens.length()];
        for (int i = 0; i < techniciens.length(); i++) {
            JSONObject technicien = techniciens.getJSONObject(i);
            emails[i] = technicien.getString("email");
            ids[i] = technicien.getString("id");
        }

        new AlertDialog.Builder(this)
                .setTitle("Choisir un technicien")
                .setItems(emails, (dialog, index) -> confirmerAffectation(emails[index], ids[index]))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmerAffectation(String email, String technicienId) {
        confirmer("Confirmer l’affectation à " + email + " ?", () -> {
            new IncidentApi().affecter(incidentId, technicienId);
            return true;
        });
    }

    private void confirmerResolution(String question, boolean acceptee) {
        confirmer(question, () -> {
            new IncidentApi().valider(incidentId, acceptee);
            return true;
        });
    }



    private void choisirPhoto(int type) {
        if (pending) return;
        memoriserCommentaire();

        String titre = type == PHOTO_AVANT ? "Photo avant" : "Photo après";
        String[] sources = {"Choisir dans la galerie", "Prendre une photo"};

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setItems(sources, (dialog, choix) -> {
                    try {
                        if (choix == 0) {
                            PhotoIncident.choisir(this, type);
                        } else {
                            PhotoIncident.camera(this, type + DECALAGE_CAMERA);
                        }
                    } catch (Exception e) {
                        message(R.string.photo_error);
                    }
                })
                .show();
    }


    private void enregistrerPhoto(int type, Intent data) {
        verrouillerEcran();

        request(() -> {
            String photo = PhotoIncident.encoder(this, data);
            if (type == PHOTO_AVANT) {
                new IncidentApi().photoAvant(incidentId, photo);
                return "";
            }
            return PhotoIncident.stocker(this, photo);
        }, chemin -> {
            pending = false;
            if (type == PHOTO_APRES) {
                if (cheminPhotoApres != null) new File(cheminPhotoApres).delete();
                cheminPhotoApres = chemin;
            }
            refresh();
        }, () -> {
            pending = false;
            message(R.string.photo_error);
            refresh();
        });
    }

    private void envoyerPourValidation() {
        memoriserCommentaire();
        String texte = commentaire.trim();

        if (preuve("photoAvant") == null || cheminPhotoApres == null || texte.isEmpty()) {
            Toast.makeText(this, "Les deux photos et le commentaire sont obligatoires.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String chemin = cheminPhotoApres;
        confirmer("Envoyer les preuves ?", () -> {
            new IncidentApi().soumettre(incidentId, PhotoIncident.lire(chemin), texte);
            return true;
        });
    }


    private void confirmer(String question, Callable<Boolean> operation) {
        new AlertDialog.Builder(this)
                .setMessage(question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> executer(operation))
                .show();
    }

    private void executer(Callable<Boolean> operation) {
        if (pending) return;
        verrouillerEcran();
        info.setText(R.string.loading);

        request(operation, ok -> {
            pending = false;
            refresh();
        }, () -> {
            pending = false;
            message(R.string.failure);
            refresh();
        });
    }



    private void ajouterTexte(String texte) {
        TextView vue = new TextView(this);
        vue.setText(texte);
        vue.setTextSize(16);
        vue.setTextColor(Color.parseColor("#173247"));
        vue.setPadding(0, dp(14), 0, dp(6));
        actions.addView(vue);
    }

    private void ajouterBouton(String libelle, Runnable action) {
        Button bouton = new Button(this);
        bouton.setText(libelle);
        bouton.setAllCaps(false);
        bouton.setMinHeight(dp(50));
        bouton.setTextColor(getColor(R.color.ink));
        bouton.setBackgroundResource(R.drawable.bg_button_secondary);
        bouton.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams parametres = pleineLargeur();
        parametres.topMargin = dp(8);
        actions.addView(bouton, parametres);
    }


    private void ajouterBoutonEtat(String libelle, String nouvelEtat) {
        ajouterBouton(libelle, () -> confirmer("Confirmer cette modification ?", () -> {
            new IncidentApi().changerEtat(incidentId, nouvelEtat);
            return true;
        }));
    }

    private void ajouterImage(String titre, String donnees) {
        if (donnees == null) return;

        ajouterTexte(titre);
        ImageView vue = creerImageView(titre);
        PhotoIncident.afficher(vue, donnees);
        actions.addView(vue, pleineLargeur());
    }

    private void ajouterApercuPhotoApres() {
        if (cheminPhotoApres == null) return;

        ImageView apercu = creerImageView("Photo après sélectionnée");
        apercu.setImageURI(Uri.fromFile(new File(cheminPhotoApres)));
        actions.addView(apercu, pleineLargeur());
    }

    private void ajouterChampCommentaire() {
        champCommentaire = new EditText(this);
        champCommentaire.setHint("Décrivez les travaux réalisés");
        champCommentaire.setText(commentaire);
        champCommentaire.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        champCommentaire.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(LONGUEUR_MAX_COMMENTAIRE)
        });
        actions.addView(champCommentaire, pleineLargeur());
    }

    private ImageView creerImageView(String description) {
        ImageView vue = new ImageView(this);
        vue.setContentDescription(description);
        vue.setAdjustViewBounds(true);
        vue.setMaxHeight(dp(HAUTEUR_MAX_IMAGE_DP));
        return vue;
    }

    private LinearLayout.LayoutParams pleineLargeur() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }


    private void verrouillerEcran() {
        memoriserCommentaire();
        pending = true;
        champCommentaire = null;
        actions.removeAllViews();
    }

    private void memoriserCommentaire() {
        if (champCommentaire != null) {
            commentaire = champCommentaire.getText().toString();
        }
    }

    private String preuve(String cle) {
        return preuves.isNull(cle) ? null : preuves.optString(cle, null);
    }

    private int dp(int valeur) {
        return (int) (valeur * getResources().getDisplayMetrics().density + 0.5f);
    }
}