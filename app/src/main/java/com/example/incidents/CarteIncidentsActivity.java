package com.example.incidents;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


public class CarteIncidentsActivity extends Ecran {

    // ───────────────────────────── Constantes ─────────────────────────────

    private static final String SCHEMA_INCIDENT = "incident";
    private static final String PREFIXE_LIEN = SCHEMA_INCIDENT + "://fiche/";
    private static final String FORMAT_ID = "[0-9a-f]{24}";
    private static final String URL_OPENSTREETMAP =
            "https://www.openstreetmap.org/?mlat=%.6f&mlon=%.6f#map=17/%.6f/%.6f";

    // Placement des points, en pourcentage de la carte
    private static final int MARGE = 10;
    private static final int ZONE_UTILE = 80;
    private static final int CENTRE = 50;

    private static final String ENTETE_HTML =
            "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                    + "<style>"
                    + "body{font:15px sans-serif;color:#173247;background:#f4f7f8;margin:8px}"
                    + "main{position:relative;height:60vh;border:1px solid #cbd5e1;border-radius:12px;"
                    + "overflow:hidden;background-color:#e8f1ef;"
                    + "background-image:linear-gradient(#b7cecb66 1px,transparent 1px),"
                    + "linear-gradient(90deg,#b7cecb66 1px,transparent 1px);background-size:20% 20%}"
                    + "a{color:#173247}"
                    + "main a{position:absolute;transform:translate(-50%,-50%);color:white;"
                    + "text-decoration:none;background:#2563eb;border:2px solid white;border-radius:100%;"
                    + "padding:7px;font-weight:bold;min-width:16px;text-align:center}"
                    + ".ok{background:#059669}"
                    + ".act{background:#d97706}"
                    + ".no{background:#dc2626}"
                    + "li{padding:7px}"
                    + "</style>"
                    + "<h3>Carte des coordonnées GPS</h3><p>";

    // ─────────────────────────────── Modèle ───────────────────────────────


    private static final class PointCarte {
        final JSONObject incident;
        final String id;
        final double latitude;
        final double longitude;

        PointCarte(JSONObject incident, String id, double latitude, double longitude) {
            this.incident = incident;
            this.id = id;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }



    private WebView carte;
    private final Map<String, PointCarte> pointsParId = new HashMap<>();



    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_carte_incidents);
        click(R.id.back, this::finish);
        carte = findViewById(R.id.mapview);
        configurerCarte();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (role() != null) refresh();
    }

    @Override
    protected void onDestroy() {
        if (carte != null) {
            carte.stopLoading();
            carte.destroy();
        }
        super.onDestroy();
    }



    private void configurerCarte() {
        WebSettings reglages = carte.getSettings();
        reglages.setBuiltInZoomControls(true);
        reglages.setDisplayZoomControls(false);


        reglages.setAllowFileAccess(false);
        reglages.setAllowContentAccess(false);
        reglages.setJavaScriptEnabled(false);
        reglages.setBlockNetworkLoads(true);

        carte.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView vue, WebResourceRequest requete) {
                ouvrirLien(requete.getUrl());
                return true;
            }
        });
    }



    @Override
    void refresh() {
        pointsParId.clear();
        afficherHtml("<p>Chargement…</p>");

        request(() -> new IncidentApi().lister(),
                this::afficherIncidents,
                () -> afficherHtml("<p>Serveur indisponible.</p>"));
    }

    private void afficherIncidents(JSONArray incidents) {
        pointsParId.clear();
        List<PointCarte> points = extrairePoints(incidents);
        for (PointCarte point : points) {
            pointsParId.put(point.id, point);
        }
        afficherHtml(construirePage(points, incidents.length()));
    }

    private void afficherHtml(String html) {
        carte.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }




    private List<PointCarte> extrairePoints(JSONArray incidents) {
        List<PointCarte> points = new ArrayList<>();

        for (int i = 0; i < incidents.length(); i++) {
            JSONObject incident = incidents.optJSONObject(i);
            if (incident == null) continue;

            double[] coordonnees = lireCoordonnees(incident);
            if (coordonnees == null) continue;

            String id = incident.optString("id");
            if (!id.matches(FORMAT_ID)) continue;

            points.add(new PointCarte(incident, id, coordonnees[0], coordonnees[1]));
        }
        return points;
    }


    private double[] lireCoordonnees(JSONObject incident) {
        String[] parties = incident.optString("localisation").trim().split("\\s*,\\s*");
        if (parties.length != 2) return null;

        try {
            double latitude = Double.parseDouble(parties[0]);
            double longitude = Double.parseDouble(parties[1]);

            boolean valide = Double.isFinite(latitude)
                    && Double.isFinite(longitude)
                    && Math.abs(latitude) <= 90
                    && Math.abs(longitude) <= 180;

            return valide ? new double[]{latitude, longitude} : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private String construirePage(List<PointCarte> points, int total) {
        StringBuilder html = new StringBuilder(ENTETE_HTML);
        html.append(points.size())
                .append(" géolocalisé(s) sur ")
                .append(total)
                .append(" derniers incidents accessibles. Vue schématique sans fond de rues. N ↑</p>");

        if (points.isEmpty()) {
            html.append("<p>Aucune coordonnée GPS. Créez un signalement avec le bouton ")
                    .append("Utiliser ma position ou une paire latitude, longitude.</p>");
        } else {
            ajouterCarte(html, points);
            ajouterListe(html, points);
        }
        return html.toString();
    }


    private void ajouterCarte(StringBuilder html, List<PointCarte> points) {
        double ouest = 180, est = -180, sud = 90, nord = -90;
        for (PointCarte point : points) {
            ouest = Math.min(ouest, point.longitude);
            est = Math.max(est, point.longitude);
            sud = Math.min(sud, point.latitude);
            nord = Math.max(nord, point.latitude);
        }

        html.append("<main>");
        int numero = 0;
        for (PointCarte point : points) {
            double x = position(point.longitude - ouest, est - ouest);
            double y = position(nord - point.latitude, nord - sud);

            html.append("<a class='").append(classeCss(ListeActivity.etat(point.incident)))
                    .append("' style='left:").append(x)
                    .append("%;top:").append(y)
                    .append("%' href='").append(PREFIXE_LIEN).append(point.id)
                    .append("'>").append(++numero).append("</a>");
        }
        html.append("</main>")
                .append("<p>● bleu : autres états · vert : résolu · ")
                .append("orange : en cours/à valider · rouge : refusé</p>");
    }

    private void ajouterListe(StringBuilder html, List<PointCarte> points) {
        html.append("<ol>");
        for (PointCarte point : points) {
            html.append("<li><a href='").append(PREFIXE_LIEN).append(point.id).append("'>")
                    .append(TextUtils.htmlEncode(point.incident.optString("description")))
                    .append("</a> — ")
                    .append(TextUtils.htmlEncode(ListeActivity.etat(point.incident)))
                    .append("</li>");
        }
        html.append("</ol>");
    }

    private double position(double ecart, double etendue) {
        return etendue == 0 ? CENTRE : MARGE + ZONE_UTILE * ecart / etendue;
    }

    private String classeCss(String etat) {
        switch (etat) {
            case "Résolu":
                return "ok";
            case "Refusé":
                return "no";
            case "En cours":
            case "À valider":
                return "act";
            default:
                return "";
        }
    }


    private void ouvrirLien(Uri lien) {
        if (!SCHEMA_INCIDENT.equals(lien.getScheme())) return;

        PointCarte point = pointsParId.get(lien.getLastPathSegment());
        if (point != null) proposerActions(point);
    }

    private void proposerActions(PointCarte point) {
        String titre = point.incident.optString("description")
                + " — " + ListeActivity.etat(point.incident);
        String[] choix = {"Ouvrir la fiche", "Ouvrir sur OpenStreetMap (Internet)"};

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setItems(choix, (dialog, index) -> {
                    if (index == 0) {
                        detail(point.id);
                    } else {
                        confirmerCarteExterne(point);
                    }
                })
                .setNegativeButton("Fermer", null)
                .show();
    }

    private void confirmerCarteExterne(PointCarte point) {
        new AlertDialog.Builder(this)
                .setTitle("Ouvrir une carte externe ?")
                .setMessage("Les coordonnées de cet incident seront transmises au site de cartographie.")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Ouvrir", (dialog, which) -> ouvrirOpenStreetMap(point))
                .show();
    }

    private void ouvrirOpenStreetMap(PointCarte point) {
        String url = String.format(Locale.US, URL_OPENSTREETMAP,
                point.latitude, point.longitude, point.latitude, point.longitude);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            message(R.string.failure);
        }
    }
}