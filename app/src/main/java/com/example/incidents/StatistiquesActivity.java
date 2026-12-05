/*
 * Projet : Gestion des incidents
 * Fichier : StatistiquesActivity.java
 * Description : Indicateurs de résolution et répartition par lieu
 * Responsable(s) :
 * - Mguadda Yassine
 */
package com.example.incidents;
import android.os.Bundle;
import android.widget.TextView;
import java.util.*;
import org.json.*;
public class StatistiquesActivity extends Ecran {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_statistiques);click(R.id.back,this::finish);refresh();}
    void refresh(){
        JSONArray rows=new Demo(this).rows;TreeMap<String,Integer> lieux=new TreeMap<>();int count=0;long duree=0;
        for(int i=0;i<rows.length();i++){
            JSONObject r=rows.optJSONObject(i);
            String lieu=r.optString("localisation");
            lieux.put(lieu,lieux.containsKey(lieu)?lieux.get(lieu)+1:1);
            if(r.has("finished")){
                count++;duree+=r.optLong("finished")-r.optLong("created");}
        }
        StringBuilder zones=new StringBuilder();
        for(String k:lieux.keySet())zones.append(k).append(" · ").append(lieux.get(k)).append("\n");
        ((TextView)findViewById(R.id.info)).setText(getString(R.string.metric,count,rows.length(),count==0?getString(R.string.none):getString(R.string.hours,duree/3600000.0/count),zones));
    }
}
