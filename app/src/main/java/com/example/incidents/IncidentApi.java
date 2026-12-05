/* Projet : Gestion des incidents | Responsable initial : Baoutoul Anouar */
package com.example.incidents;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class IncidentApi {
    private static final String DEFAULT_SERVER = "http://10.0.2.2:5081";
    private static volatile String server = DEFAULT_SERVER;
    private final String urlApi;

    IncidentApi() { this(server); }
    IncidentApi(String adresse) { urlApi = normaliser(adresse) + "/api/incidents"; }

    static void configurer(Context context) {
        String saved = context.getSharedPreferences("incidenttrack_server", Context.MODE_PRIVATE)
                .getString("adresse", DEFAULT_SERVER);
        try { server = normaliser(saved); }
        catch (IllegalArgumentException e) { server = DEFAULT_SERVER; }
    }
    static String adresse() { return server; }
    static void enregistrer(Context context, String adresse) {
        String value = normaliser(adresse);
        context.getSharedPreferences("incidenttrack_server", Context.MODE_PRIVATE)
                .edit().putString("adresse", value).apply();
        server = value;
    }
    static String normaliser(String value) {
        try {
            String s = value.trim().replaceAll("/+$", "");
            if (s.endsWith("/api/incidents")) s = s.substring(0, s.length() - "/api/incidents".length());
            URI uri = new URI(s);
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())
                    || uri.getPort() > 65535 || uri.getPort() == 0) throw new IllegalArgumentException();
            return s;
        } catch (Exception e) {
            throw new IllegalArgumentException("Adresse invalide. Exemple : http://10.0.2.2:5081");
        }
    }

    JSONArray lister() throws Exception { return new JSONArray(requete("", "GET", null)); }
    JSONObject lire(String id) throws Exception {
        return new JSONObject(requete("/" + android.net.Uri.encode(id), "GET", null));
    }
    JSONObject creer(String description, String localisation, String categorie, String urgence) throws Exception {
        return creer(description, localisation, categorie, urgence, null);
    }
    JSONObject creer(String description, String localisation, String categorie, String urgence, String photo) throws Exception {
        JSONObject corps = new JSONObject();
        if (photo != null) corps.put("photo", photo);
        corps.put("description", description);
        corps.put("localisation", localisation);
        corps.put("categorie", categorie);
        corps.put("urgence", urgence);
        return new JSONObject(requete("", "POST", corps));
    }
    void changerEtat(String id, String etat) throws Exception {
        JSONObject corps = new JSONObject();
        corps.put("etat", etat);
        requete("/" + android.net.Uri.encode(id) + "/etat", "PUT", corps);
    }
    JSONObject preuves(String id) throws Exception { return new JSONObject(requete("/" + android.net.Uri.encode(id) + "/preuves", "GET", null)); }
    void photoAvant(String id, String photo) throws Exception { requete("/"+android.net.Uri.encode(id)+"/avant", "PUT", new JSONObject().put("photo",photo)); }
    void soumettre(String id,String photo,String commentaire) throws Exception { requete("/"+android.net.Uri.encode(id)+"/intervention", "PUT", new JSONObject().put("photoApres",photo).put("commentaire",commentaire)); }
    void valider(String id,boolean valide) throws Exception { requete("/"+android.net.Uri.encode(id)+"/validation", "PUT", new JSONObject().put("valide",valide)); }
    private String requete(String chemin, String methode, JSONObject corps) throws IOException {
        HttpURLConnection connexion = (HttpURLConnection) new URL(urlApi + chemin).openConnection();
        try {
            connexion.setRequestMethod(methode);
            connexion.setConnectTimeout(5000);
            connexion.setReadTimeout(30000);
            connexion.setRequestProperty("Accept", "application/json");
            if (corps != null) {
                connexion.setDoOutput(true);
                connexion.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream sortie = connexion.getOutputStream()) {
                    sortie.write(corps.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int statut = connexion.getResponseCode();
            if (statut < 200 || statut >= 300) throw new IOException("Réponse HTTP " + statut);
            if (statut == 204) return "";
            try (BufferedReader entree = new BufferedReader(new InputStreamReader(connexion.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder texte = new StringBuilder();
                String ligne;
                while ((ligne = entree.readLine()) != null) texte.append(ligne);
                return texte.toString();
            }
        } finally { connexion.disconnect(); }
    }
}
