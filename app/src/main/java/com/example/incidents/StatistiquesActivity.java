/* Projet : Gestion des incidents | Responsable initial : Mguadda Yassine */
package com.example.incidents;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.ProgressBar;
import java.util.*;
import org.json.*;

public class StatistiquesActivity extends Ecran {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); setContentView(R.layout.activity_statistiques);
        click(R.id.back,this::finish); click(R.id.refresh,this::refresh);
    }
    @Override protected void onResume() { super.onResume(); refresh(); }
    @Override void refresh() {
        TextView info=findViewById(R.id.info);
        TextView taux=findViewById(R.id.it_rate);
        ProgressBar bar=findViewById(R.id.it_rate_bar);
        info.setText(R.string.loading); taux.setText("—"); bar.setProgress(0);
        request(()->new IncidentApi().lister(), this::afficher, ()->info.setText(R.string.failure));
    }
    private void afficher(JSONArray rows) {
        TreeMap<String,Integer> lieux=new TreeMap<>();
        LinkedHashMap<String,Integer> etats=new LinkedHashMap<>();
        for(String e:new String[]{"Signalé","Validé","Assigné","En cours","À valider","Résolu","Refusé"}) etats.put(e,0);
        int total=0;
        for(int i=0;i<rows.length();i++) {
            JSONObject row=rows.optJSONObject(i); if(row==null) continue; total++;
            String etat=ListeActivity.etat(row);
            etats.put(etat,etats.getOrDefault(etat,0)+1);
            String lieu=row.optString("localisation");
            lieux.put(lieu,lieux.getOrDefault(lieu,0)+1);
        }
        int resolus=etats.getOrDefault("Résolu",0);
        int taux=total==0?0:Math.round(100f*resolus/total);
        ((TextView)findViewById(R.id.it_rate)).setText(total==0?"Aucun incident":taux+" %  ·  "+resolus+" / "+total+" résolus");
        ((ProgressBar)findViewById(R.id.it_rate_bar)).setProgress(taux);
        StringBuilder s=new StringBuilder("Total : ").append(total).append("\n\nPar statut\n");
        for(String e:etats.keySet()) s.append(e).append(" : ").append(etats.get(e)).append("\n");
        s.append("\nPar localisation\n");
        for(String l:lieux.keySet()) s.append(l).append(" : ").append(lieux.get(l)).append("\n");
        s.append("\nDélai moyen : non disponible (dates non fournies par l’API).");
        ((TextView)findViewById(R.id.info)).setText(s);
    }
}
