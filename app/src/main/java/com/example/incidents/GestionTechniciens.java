// Projet : Gestion des incidents | Gestion des techniciens | Responsable : Mguadda Yassine
package com.example.incidents;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


final class GestionTechniciens {

    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 12;
    private static final int LONGUEUR_MAX_MOT_DE_PASSE = 128;



    static void afficher(Ecran ecran) {
        ecran.request(() -> new IncidentApi().gestionTechniciens(),
                techniciens -> afficherListe(ecran, techniciens),
                () -> ecran.message(R.string.failure));
    }

    private static void afficherListe(Ecran ecran, JSONArray techniciens)
            throws JSONException {
        if (techniciens.length() == 0) {
            afficherListeVide(ecran);
            return;
        }

        String[] libelles = new String[techniciens.length()];
        for (int i = 0; i < techniciens.length(); i++) {
            JSONObject technicien = techniciens.getJSONObject(i);
            String statut = estActif(technicien) ? "Actif" : "Désactivé";
            libelles[i] = technicien.optString("email") + " · " + statut;
        }

        new AlertDialog.Builder(ecran)
                .setTitle("Gestion des techniciens")
                .setItems(libelles, (dialog, index) ->
                        afficherOptions(ecran, techniciens.optJSONObject(index)))
                .setNegativeButton("Fermer", null)
                .show();
    }

    private static void afficherListeVide(Ecran ecran) {
        new AlertDialog.Builder(ecran)
                .setTitle("Techniciens")
                .setMessage("Aucun compte. Utilisez Créer un technicien.")
                .setPositiveButton("OK", null)
                .show();
    }



    private static void afficherOptions(Ecran ecran, JSONObject technicien) {
        if (technicien == null) return;

        String id = technicien.optString("id");
        boolean actif = estActif(technicien);
        String[] options = {
                actif ? "Désactiver le compte" : "Réactiver le compte",
                "Réinitialiser le mot de passe"
        };

        new AlertDialog.Builder(ecran)
                .setTitle(technicien.optString("email"))
                .setItems(options, (dialog, choix) -> {
                    if (choix == 0) {
                        confirmerActivation(ecran, id, actif);
                    } else {
                        saisirMotDePasse(ecran, id);
                    }
                })
                .setNegativeButton("Retour", (dialog, which) -> afficher(ecran))
                .show();
    }


    private static void confirmerActivation(Ecran ecran, String id, boolean actif) {
        String consequence = actif
                ? "Les sessions seront révoquées. "
                + "Un compte avec une intervention active ne peut pas être désactivé."
                : "Le technicien pourra se reconnecter.";

        new AlertDialog.Builder(ecran)
                .setTitle("Confirmer ?")
                .setMessage(consequence)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Confirmer", (dialog, which) ->
                        changerActivation(ecran, id, !actif))
                .show();
    }

    private static void changerActivation(Ecran ecran, String id, boolean activer) {
        ecran.request(() -> {
                    new IncidentApi().activerTechnicien(id, activer);
                    return true;
                },
                ok -> afficher(ecran),
                () -> afficherToast(ecran,
                        "Opération refusée : vérifier les interventions actives et actualiser."));
    }



    private static void saisirMotDePasse(Ecran ecran, String id) {
        EditText champ = new EditText(ecran);
        champ.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        champ.setHint("Nouveau mot de passe ("
                + LONGUEUR_MIN_MOT_DE_PASSE + " caractères min.)");

        AlertDialog dialogue = new AlertDialog.Builder(ecran)
                .setTitle("Réinitialiser le mot de passe")
                .setView(champ)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Enregistrer", null)
                .create();
        dialogue.show();


        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(vue -> {
            String motDePasse = champ.getText().toString();

            if (motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE
                    || motDePasse.length() > LONGUEUR_MAX_MOT_DE_PASSE) {
                champ.setError(LONGUEUR_MIN_MOT_DE_PASSE + " à "
                        + LONGUEUR_MAX_MOT_DE_PASSE + " caractères");
                return;
            }

            champ.setText("");
            dialogue.dismiss();
            enregistrerMotDePasse(ecran, id, motDePasse);
        });
    }

    private static void enregistrerMotDePasse(Ecran ecran, String id, String motDePasse) {
        ecran.request(() -> {
                    new IncidentApi().resetTechnicien(id, motDePasse);
                    return true;
                },
                ok -> {
                    afficherToast(ecran, "Mot de passe modifié. Sessions révoquées.");
                    afficher(ecran);
                },
                () -> ecran.message(R.string.failure));
    }



    private static boolean estActif(JSONObject technicien) {
        return technicien.optBoolean("actif", true);
    }

    private static void afficherToast(Ecran ecran, String texte) {
        Toast.makeText(ecran, texte, Toast.LENGTH_LONG).show();
    }
}