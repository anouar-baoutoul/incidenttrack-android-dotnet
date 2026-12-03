/*
 * Projet : Gestion des incidents
 * Fichier : IncidentApi.java
 * Description : Client HTTP de l’API ASP.NET Core
 * Responsable(s) :
 * - Baoutoul Anouar
 */
package com.example.incidents;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class IncidentApi {
    private static final String URL_API = "http://10.0.2.2:5081/api/incidents";

    JSONArray lister() throws Exception {
        return new JSONArray(requete("", "GET", null));
    }

    JSONObject lire(String id) throws Exception { return new JSONObject(requete("/" + android.net.Uri.encode(id), "GET", null)); }

    JSONObject creer(String description, String localisation, String categorie, String urgence) throws Exception {
        JSONObject corps = new JSONObject();
        corps.put("description", description);
        corps.put("localisation", localisation);
        corps.put("categorie", categorie);
        corps.put("urgence", urgence);
        return new JSONObject(requete("", "POST", corps));
    }

    private String requete(String chemin, String methode, JSONObject corps) throws IOException {
        HttpURLConnection connexion = (HttpURLConnection) new URL(URL_API + chemin).openConnection();
        try {
            connexion.setRequestMethod(methode);
            connexion.setConnectTimeout(5000);
            connexion.setReadTimeout(10000);
            connexion.setRequestProperty("Accept", "application/json");
            if (corps != null) {
                connexion.setDoOutput(true);
                connexion.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream sortie = connexion.getOutputStream()) {
                    sortie.write(corps.toString().getBytes(StandardCharsets.UTF_8));
                }
            }

            int statut = connexion.getResponseCode();
            if (statut < 200 || statut >= 300) {
                throw new IOException("Réponse HTTP " + statut);
            }
            try (BufferedReader entree = new BufferedReader(new InputStreamReader(
                    connexion.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder texte = new StringBuilder();
                String ligne;
                while ((ligne = entree.readLine()) != null) {
                    texte.append(ligne);
                }
                return texte.toString();
            }
        } finally {
            connexion.disconnect();
        }
    }
}
