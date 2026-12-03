/*
 * Projet : Gestion des incidents
 * Fichier : CarteIncidentsActivity.java
 * Description : Carte géographique des incidents avec marqueurs ouvrant la fiche
 * Responsable(s) :
 * - Baoutoul Anouar
 */
package com.example.incidents;
import android.os.Bundle;
import android.webkit.*;
import android.net.Uri;
import android.text.TextUtils;
import org.json.*;
public class CarteIncidentsActivity extends Ecran {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);setContentView(R.layout.activity_carte_incidents);click(R.id.back,this::finish);
        WebView map=findViewById(R.id.mapview);map.getSettings().setBuiltInZoomControls(true);map.getSettings().setDisplayZoomControls(false);
        map.getSettings().setUseWideViewPort(true);map.getSettings().setLoadWithOverviewMode(true);
        map.getSettings().setAllowFileAccess(false);map.getSettings().setAllowContentAccess(false);
        map.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
                Uri uri=req.getUrl();if("incident".equals(uri.getScheme()))detail(uri.getLastPathSegment());return true;
            }
        });
        // Carte locale des coordonnées, sans clé réseau. Projection équirectangulaire.
        JSONArray rows=new Demo(this).rows;double west=180,east=-180,south=90,north=-90;
        for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(!r.has("lat"))continue;
            double lat=r.optDouble("lat"),lon=r.optDouble("lon");west=Math.min(west,lon);east=Math.max(east,lon);south=Math.min(south,lat);north=Math.max(north,lat);}
        StringBuilder html=new StringBuilder("<meta name='viewport' content='width=device-width'><style>body{font:15px sans-serif;color:#173247;margin:0;padding:8px;background:#f3f6f8}main{position:relative;height:72vh;background-color:#e7f3f1;background-image:linear-gradient(135deg,#e7f3f1,#d9ebe7);border:1px solid #d9e3e8;border-radius:18px;overflow:hidden}a{position:absolute;text-decoration:none;color:#173247;background:#fff;padding:7px 10px;border-radius:14px;border:1px solid #d9e3e8;box-shadow:0 2px 6px #17324722;max-width:45%;font-weight:600}</style><main>");
        for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(!r.has("lat"))continue;
            int x=5+(int)(58*(r.optDouble("lon")-west)/Math.max(.00001,east-west));
            int y=5+(int)(78*(north-r.optDouble("lat"))/Math.max(.00001,north-south));
            html.append("<a style='left:").append(x).append("%;top:").append(y).append("%' href='incident://fiche/").append(r.optString("id")).append("'>")
              .append("Résolu".equals(r.optString("etat"))?"🟢":"En cours".equals(r.optString("etat"))?"🟠":"🔵").append(TextUtils.htmlEncode(r.optString("description"))).append("</a>");
        }
        map.loadDataWithBaseURL(null,html.append("</main>").toString(),"text/html","UTF-8",null);
    }
}
