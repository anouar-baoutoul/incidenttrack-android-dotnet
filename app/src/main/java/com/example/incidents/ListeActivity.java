/* Projet : Gestion des incidents | Responsable initial : Talibi Adam */
package com.example.incidents;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.ArrayList;

abstract class ListeActivity extends Ecran {
    private final ArrayList<JSONObject> visibles = new ArrayList<>();
    private JSONArray incidents = new JSONArray();
    private ArrayAdapter<JSONObject> adapter;
    private TextView info, summary;
    private String urgence = "";
    private boolean charge;
    abstract int layout();
    boolean include(JSONObject row) { return true; }

    static String etat(JSONObject r) {
        String e = r.optString("etat");
        return "declare".equals(e) ? "Signalé" : e;
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(layout());
        if (state != null) urgence = state.getString("urgenceFiltre", "");
        info = findViewById(R.id.info);
        summary = findViewById(R.id.it_summary);
        ListView liste = findViewById(R.id.list);
        adapter = new ArrayAdapter<JSONObject>(this, R.layout.item_incident, visibles) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                View ligne = convertView;
                if (ligne == null) ligne = getLayoutInflater().inflate(R.layout.item_incident, parent, false);
                JSONObject incident = getItem(position);
                TextView titre = ligne.findViewById(R.id.incident_title);
                TextView sousTitre = ligne.findViewById(R.id.incident_subtitle);
                TextView statut = ligne.findViewById(R.id.incident_status);
                titre.setText(incident.optString("description"));
                String priorite = incident.isNull("urgence") ? getString(R.string.fallback) : incident.optString("urgence");
                String e = etat(incident);
                sousTitre.setText(incident.optString("localisation") + " · " + priorite);
                statut.setText(e);
                String fg = "#334155", bg = "#E2E8F0";
                switch (e) {
                    case "Signalé": fg="#92400E"; bg="#FEF3C7"; break;
                    case "Validé": fg="#6D28D9"; bg="#EDE9FE"; break;
                    case "Assigné": fg="#1D4ED8"; bg="#DBEAFE"; break;
                    case "En cours": fg="#155E75"; bg="#CFFAFE"; break;
                    case "À valider": fg="#92400E"; bg="#FEF3C7"; break;
                    case "Résolu": fg="#065F46"; bg="#D1FAE5"; break;
                    case "Refusé": fg="#991B1B"; bg="#FEE2E2"; break;
                }
                GradientDrawable chip = new GradientDrawable();
                chip.setColor(Color.parseColor(bg));
                chip.setCornerRadius(24 * getResources().getDisplayMetrics().density);
                statut.setBackground(chip);
                statut.setTextColor(Color.parseColor(fg));
                return ligne;
            }
        };
        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, vue, position, id) -> {
            JSONObject incident = (JSONObject) parent.getItemAtPosition(position);
            detail(incident.optString("id"));
        });
        click(R.id.refresh, this::refresh);
    }
    @Override protected void onResume() { super.onResume(); refresh(); }
    @Override void refresh() {
        info.setText(R.string.loading);
        request(() -> new IncidentApi().lister(), this::afficher, () -> {
            info.setText(R.string.failure);
            if (summary != null) summary.setText("Serveur indisponible");
            charge = false;
            incidents = new JSONArray();
            visibles.clear(); adapter.notifyDataSetChanged();
        });
    }
    private void afficher(JSONArray donnees) {
        incidents = donnees; charge = true; appliquerFiltre();
        if (summary == null) return;
        int total=0, resolus=0, attente=0, actifs=0;
        for (int i=0; i<incidents.length(); i++) {
            JSONObject row=incidents.optJSONObject(i);
            if (row==null || !include(row)) continue;
            total++;
            String e=etat(row);
            if ("Résolu".equals(e)) resolus++;
            if ("Signalé".equals(e) || "Validé".equals(e) || "À valider".equals(e)) attente++;
            if ("Assigné".equals(e) || "En cours".equals(e)) actifs++;
        }
        summary.setText(total + " au total   ·   " + resolus + " résolus\n" + attente + " à traiter   ·   " + actifs + " actifs");
    }
    private void appliquerFiltre() {
        visibles.clear();
        for (int i=0; i<incidents.length(); i++) {
            JSONObject incident=incidents.optJSONObject(i);
            if (incident!=null && include(incident) && (urgence.isEmpty() || urgence.equals(incident.optString("urgence")))) visibles.add(incident);
        }
        adapter.notifyDataSetChanged();
        if (!charge) return;
        if (!urgence.isEmpty()) info.setText(getString(R.string.resultat_filtre, urgence, visibles.size()));
        else info.setText(visibles.isEmpty() ? R.string.empty : R.string.source_live);
    }
    @Override public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.filtre_urgence).setVisible(true);
        return super.onPrepareOptionsMenu(menu);
    }
    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId()!=R.id.filtre_urgence) return super.onOptionsItemSelected(item);
        String[] niveaux=getResources().getStringArray(R.array.priorites);
        String[] choix=new String[niveaux.length+1];
        choix[0]=getString(R.string.toutes_urgences);
        System.arraycopy(niveaux,0,choix,1,niveaux.length);
        int selection=Math.max(0,java.util.Arrays.asList(choix).indexOf(urgence));
        new AlertDialog.Builder(this).setTitle(R.string.filtre_urgence)
                .setSingleChoiceItems(choix,selection,(dialog,index)->{
                    urgence=index==0?"":choix[index]; appliquerFiltre(); dialog.dismiss();
                }).setNegativeButton(R.string.cancel,null).show();
        return true;
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state); state.putString("urgenceFiltre",urgence);
    }
}
