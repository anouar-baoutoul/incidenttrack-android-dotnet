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
    private final String host;
    private static volatile Session session;
    private static final class Session {
        final String host, token, role;
        Session(String h,String t,String r){host=h;token=t;role=r;}
    }
    static String role(){Session s=session;return s!=null&&s.host.equals(server)?s.role:null;
    }
    static void deconnexion(){
        session=null;
    }
    static class HttpErreur extends IOException {
        final int statut;
        HttpErreur(int s){
            super("Réponse HTTP "+s);statut=s;}
    }

    IncidentApi() {
        this(server); }
    IncidentApi(String adresse) {
        host=normaliser(adresse);urlApi = host + "/api/incidents";
    }

    static void configurer(Context context) {
        String saved = context.getSharedPreferences("incidenttrack_server", Context.MODE_PRIVATE)
                .getString("adresse", DEFAULT_SERVER);
        try { server = normaliser(saved); }
        catch (IllegalArgumentException e) { server = DEFAULT_SERVER; }
    }
    static String adresse() {
        return server;
    }
    static void enregistrer(Context context, String adresse) {
        String value = normaliser(adresse);
        context.getSharedPreferences("incidenttrack_server", Context.MODE_PRIVATE)
                .edit().putString("adresse", value).apply();
        deconnexion(); server = value;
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
            if("http".equalsIgnoreCase(uri.getScheme()) && !"10.0.2.2".equals(uri.getHost()) && !"localhost".equals(uri.getHost()) && !"127.0.0.1".equals(uri.getHost())) throw new IllegalArgumentException();
            return s;
        } catch (Exception e) {
            throw new IllegalArgumentException("HTTPS requis hors émulateur local. Exemple : http://10.0.2.2:5081");
        }
    }

    JSONArray lister() throws Exception {
        return new JSONArray(requete("", "GET", null)); }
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
    JSONObject preuves(String id) throws Exception {
        return new JSONObject(requete("/" + android.net.Uri.encode(id) + "/preuves", "GET", null)); }
    void photoAvant(String id, String photo) throws Exception {
        requete("/"+android.net.Uri.encode(id)+"/avant", "PUT", new JSONObject().put("photo",photo)); }
    void soumettre(String id,String photo,String commentaire) throws Exception {
        requete("/"+android.net.Uri.encode(id)+"/intervention", "PUT", new JSONObject().put("photoApres",photo).put("commentaire",commentaire)); }
    void valider(String id,boolean valide) throws Exception {
        requete("/"+android.net.Uri.encode(id)+"/validation", "PUT", new JSONObject().put("valide",valide)); }
    void inscrire(String email,String password) throws Exception {
        appel(host+"/api/auth/register","POST",new JSONObject().put("email",email).put("password",password),false);
    }
    void connecter(String email,String password,String roleAttendu) throws Exception {
        JSONObject r=new JSONObject(appel(host+"/api/auth/login","POST",new JSONObject().put("email",email).put("password",password),false));
        if(!roleAttendu.equals(r.getString("role")))throw new IOException("Ce compte ne correspond pas à cet espace.");
        if(!host.equals(server))throw new IOException("Le serveur a changé.");
        session=new Session(host,r.getString("token"),r.getString("role"));
    }
    void tester() throws Exception {
        appel(host+"/health","GET",null,false);
    }
    JSONArray techniciens() throws Exception {
        return new JSONArray(appel(host+"/api/auth/techniciens","GET",null,true));
    }
    void creerTechnicien(String email,String password) throws Exception {
        appel(host+"/api/auth/techniciens","POST",new JSONObject().put("email",email).put("password",password),true);
    }
    void affecter(String id,String tech) throws Exception {
        requete("/"+android.net.Uri.encode(id)+"/affectation","PUT",new JSONObject().put("technicienId",tech));
    }
    JSONArray historique(String id) throws Exception {
        return new JSONArray(requete("/"+android.net.Uri.encode(id)+"/historique","GET",null));
    }
    JSONArray notifications() throws Exception {
        return new JSONArray(appel(host+"/api/notifications","GET",null,true));
    }
    JSONArray gestionTechniciens() throws Exception {
        return new JSONArray(appel(host+"/api/gestion/techniciens/","GET",null,true));
    }
    void activerTechnicien(String id,boolean actif) throws Exception {
        appel(host+"/api/gestion/techniciens/"+android.net.Uri.encode(id)+"/actif","PUT",new JSONObject().put("actif",actif),true);
    }
    void resetTechnicien(String id,String pass) throws Exception {
        appel(host+"/api/gestion/techniciens/"+android.net.Uri.encode(id)+"/mot-de-passe","PUT",new JSONObject().put("password",pass),true);}
    JSONObject statistiques() throws Exception {
        return new JSONObject(appel(host+"/api/statistiques","GET",null,true));}
    private String requete(String chemin,String methode,JSONObject corps) throws IOException {
        return appel(urlApi+chemin,methode,corps,true);
    }
    private String appel(String url,String methode,JSONObject corps,boolean protege) throws IOException {
        Session courant=session;
        if(protege&&(courant==null||!courant.host.equals(host)))throw new HttpErreur(401);
        HttpURLConnection connexion = (HttpURLConnection) new URL(url).openConnection();
        try {
            connexion.setInstanceFollowRedirects(false);
            connexion.setRequestMethod(methode);
            if(protege)connexion.setRequestProperty("Authorization","Bearer "+courant.token);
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
            if(statut==401&&protege&&session==courant)deconnexion();
            if (statut < 200 || statut >= 300) throw new HttpErreur(statut);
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
