/*
 * Projet : Gestion des incidents
 * Fichier : ListeActivity.java
 * Description : ListView des incidents et ouverture du détail
 * Responsable(s) :
 * - Talibi Adam
 */
package com.example.incidents;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;

abstract class ListeActivity extends Ecran {
    private final ArrayList<JSONObject> visibles = new ArrayList<>();
    private JSONArray incidents = new JSONArray();
    private ArrayAdapter<JSONObject> adapter;
    private TextView info;
    private String urgence = "";
    private boolean charge;
    abstract int layout();
    boolean include(JSONObject row) { return true; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(layout());
        if (state != null) urgence = state.getString("urgenceFiltre", "");
        info = findViewById(R.id.info);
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
                String etat = incident.optString("etat");
                if ("declare".equals(etat)) etat = getString(R.string.signal);
                sousTitre.setText(getString(R.string.resume_ligne, incident.optString("localisation"), etat, priorite));
                statut.setText(etat);
                return ligne;
            }
        };        liste.setAdapter(adapter);
        liste.setOnItemClickListener((parent, vue, position, id) -> {
            JSONObject incident = (JSONObject) parent.getItemAtPosition(position);
            detail(incident.optString("id"));
        });
        click(R.id.refresh, this::refresh);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    @Override void refresh() {
        if (live()) {
            info.setText(R.string.loading);
            request(() -> new IncidentApi().lister(), this::afficher, () -> info.setText(R.string.failure));
        } else {
            afficher(new Demo(this).rows);
        }
    }

    private void afficher(JSONArray donnees) {
        incidents = donnees;
        charge = true;
        appliquerFiltre();
    }

    private void appliquerFiltre() {
        visibles.clear();
        for (int i = 0; i < incidents.length(); i++) {
            JSONObject incident = incidents.optJSONObject(i);
            if (incident != null && include(incident) &&
                    (urgence.isEmpty() || urgence.equals(incident.optString("urgence")))) {
                visibles.add(incident);
            }
        }
        adapter.notifyDataSetChanged();
        if (!charge) return;
        if (!urgence.isEmpty()) info.setText(getString(R.string.resultat_filtre, urgence, visibles.size()));
        else info.setText(visibles.isEmpty() ? R.string.empty : live() ? R.string.source_live : R.string.source_demo);
    }

    @Override public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.filtre_urgence).setVisible(true);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() != R.id.filtre_urgence) return super.onOptionsItemSelected(item);
        String[] niveaux = getResources().getStringArray(R.array.priorites);
        String[] choix = new String[niveaux.length + 1];
        choix[0] = getString(R.string.toutes_urgences);
        System.arraycopy(niveaux, 0, choix, 1, niveaux.length);
        int selection = Math.max(0, java.util.Arrays.asList(choix).indexOf(urgence));
        new AlertDialog.Builder(this).setTitle(R.string.filtre_urgence)
                .setSingleChoiceItems(choix, selection, (dialog, index) -> {
                    urgence = index == 0 ? "" : choix[index];
                    appliquerFiltre();
                    dialog.dismiss();
                }).setNegativeButton(R.string.cancel, null).show();
        return true;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("urgenceFiltre", urgence);
    }
}