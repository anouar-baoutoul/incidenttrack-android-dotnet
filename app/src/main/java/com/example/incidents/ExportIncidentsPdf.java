// Projet : Gestion des incidents | Export PDF des incidents | Responsable : Baoutoul Anouar

package com.example.incidents;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;

import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;


final class ExportIncidentsPdf {



    static void ecrire(Context contexte, Uri destination, List<JSONObject> incidents)
            throws Exception {
        PdfDocument document = new PdfDocument();
        try {
            composer(new Redacteur(document), incidents);
            enregistrer(contexte, destination, document);
        } finally {
            document.close();
        }
    }



    private static void composer(Redacteur redacteur, List<JSONObject> incidents) {
        redacteur.nouvellePage();
        ecrireResume(redacteur, incidents.size());

        int numero = 0;
        for (JSONObject incident : incidents) {
            ecrireIncident(redacteur, ++numero, incident);
        }
        redacteur.terminerPage();
    }

    private static void ecrireResume(Redacteur redacteur, int total) {
        redacteur.ecrireTexte("Liste filtrée · " + total + " incident(s)");
        redacteur.ecrireTexte("Export local — photos exclues");
        redacteur.sauterEspace();
    }

    private static void ecrireIncident(Redacteur redacteur, int numero, JSONObject incident) {
        redacteur.ecrireTitre(numero + ". " + incident.optString("description"));
        redacteur.ecrireTexte("Lieu : " + incident.optString("localisation"));
        redacteur.ecrireTexte("État : " + ListeActivity.etat(incident)
                + " | Urgence : " + incident.optString("urgence", "—"));
        redacteur.ecrireTexte("Catégorie : " + incident.optString("categorie", "—"));
        redacteur.sauterEspace();
    }



    private static void enregistrer(Context contexte, Uri destination, PdfDocument document)
            throws IOException {
        try (OutputStream flux =
                     contexte.getContentResolver().openOutputStream(destination, "w")) {
            if (flux == null) throw new IOException("Fichier indisponible");
            document.writeTo(flux);
        }
    }




    private static final class Redacteur {

        // Dimensions en points (page A4)
        private static final int LARGEUR_PAGE = 595;
        private static final int HAUTEUR_PAGE = 842;
        private static final int HAUTEUR_ENTETE = 66;
        private static final int MARGE_GAUCHE = 35;
        private static final int LARGEUR_TEXTE = 525;
        private static final int DEBUT_CONTENU = 92;
        private static final int LIMITE_BASSE = 795;
        private static final int INTERLIGNE = 17;
        private static final int ESPACE = 10;

        private static final int COULEUR_PRINCIPALE = Color.rgb(23, 50, 71);

        private final PdfDocument document;
        private final Paint pinceau = new Paint(Paint.ANTI_ALIAS_FLAG);
        private PdfDocument.Page page;
        private Canvas toile;
        private int numeroPage = 0;
        private float y; // position verticale de la prochaine ligne

        Redacteur(PdfDocument document) {
            this.document = document;
        }



        void nouvellePage() {
            PdfDocument.PageInfo format = new PdfDocument.PageInfo.Builder(
                    LARGEUR_PAGE, HAUTEUR_PAGE, ++numeroPage).create();
            page = document.startPage(format);
            toile = page.getCanvas();
            dessinerEntete();
            y = DEBUT_CONTENU;
        }

        void terminerPage() {
            document.finishPage(page);
            page = null;
        }

        private void changerPageSiPleine() {
            if (y > LIMITE_BASSE) {
                terminerPage();
                nouvellePage();
            }
        }

        private void dessinerEntete() {
            pinceau.setColor(COULEUR_PRINCIPALE);
            toile.drawRect(0, 0, LARGEUR_PAGE, HAUTEUR_ENTETE, pinceau);

            pinceau.setColor(Color.WHITE);
            pinceau.setTextSize(24);
            pinceau.setTypeface(Typeface.DEFAULT_BOLD);
            toile.drawText("IncidentTrack", MARGE_GAUCHE, 42, pinceau);

            pinceau.setTextSize(11);
            toile.drawText("Page " + numeroPage, 500, 42, pinceau);
        }



        void ecrireTitre(String texte) {
            ecrire(texte, Typeface.DEFAULT_BOLD, 13);
        }

        void ecrireTexte(String texte) {
            ecrire(texte, Typeface.DEFAULT, 12);
        }

        void sauterEspace() {
            y += ESPACE;
        }


        private void ecrire(String texte, Typeface police, int taille) {
            for (String paragraphe : texte.replace('\r', ' ').split("\n", -1)) {
                String reste = paragraphe;
                do {
                    changerPageSiPleine();
                    // Après le saut de page : l'en-tête modifie le pinceau
                    appliquerStyle(police, taille);

                    int longueur = reste.isEmpty() ? 0 : Math.max(1,
                            pinceau.breakText(reste, true, LARGEUR_TEXTE, null));
                    toile.drawText(reste.substring(0, longueur), MARGE_GAUCHE, y, pinceau);

                    y += INTERLIGNE;
                    reste = reste.substring(longueur);
                } while (!reste.isEmpty());
            }
        }

        private void appliquerStyle(Typeface police, int taille) {
            pinceau.setTypeface(police);
            pinceau.setTextSize(taille);
            pinceau.setColor(COULEUR_PRINCIPALE);
        }
    }
}