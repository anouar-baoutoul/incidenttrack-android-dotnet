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
    private String urgence = "", recherche = "", statutFiltre = "";
    private static final int EXPORT_PDF=8501;
    private ArrayList<JSONObject> exportRows;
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
        if (state != null) { urgence = state.getString("urgenceFiltre", ""); recherche=state.getString("recherche", ""); statutFiltre=state.getString("statutFiltre", ""); }
        info = findViewById(R.id.info);
        summary = findViewById(R.id.it_summary);
        ListView liste = findViewById(R.id.list);
        adapter = new ArrayAdapter<JSONObject>(this, R.layout.item_incident, visibles) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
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
    @Override protected void onResume() {
        super.onResume();
        refresh();
    }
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
            if(incident==null || !include(incident))continue;
            String texte=(incident.optString("description")+" "+incident.optString("localisation")+" "+incident.optString("categorie")).toLowerCase(java.util.Locale.ROOT);
            if((urgence.isEmpty() || urgence.equals(incident.optString("urgence"))) && (statutFiltre.isEmpty() || statutFiltre.equals(etat(incident))) && texte.contains(recherche.toLowerCase(java.util.Locale.ROOT)))visibles.add(incident);
        }
        adapter.notifyDataSetChanged();
        if (!charge) return;
        if (!recherche.isEmpty() || !statutFiltre.isEmpty())info.setText("Résultats : "+visibles.size()+" · parmi les 100 derniers accessibles");
        else if (!urgence.isEmpty()) info.setText(getString(R.string.resultat_filtre, urgence, visibles.size()));
        else info.setText(visibles.isEmpty() ? R.string.empty : R.string.source_live);
    }
    @Override public boolean onCreateOptionsMenu(Menu menu){super.onCreateOptionsMenu(menu);menu.add(0,8502,0,"Rechercher / filtrer");menu.add(0,8503,1,"Exporter la liste en PDF");return true;}
    @Override public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.filtre_urgence).setVisible(true);
        return super.onPrepareOptionsMenu(menu);
    }
    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId()==8502){
            filtrer();return true;}
        if(item.getItemId()==8503){
            exporter();return true;}
        if (item.getItemId()!=R.id.filtre_urgence)
            return super.onOptionsItemSelected(item);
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
    private void filtrer(){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        EditText q=new EditText(this);q.setSingleLine();
        q.setHint("Description, lieu ou catégorie");
        q.setText(recherche);l.addView(q);
        Spinner s=new Spinner(this);String[] etats={"Tous les états","Signalé","Validé","Assigné","En cours","À valider","Résolu","Refusé"};ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,etats);s.setAdapter(a);s.setSelection(Math.max(0,java.util.Arrays.asList(etats).indexOf(statutFiltre)));l.addView(s);new AlertDialog.Builder(this).setTitle("Recherche et statut").setView(l).setNegativeButton("Annuler",null).setNeutralButton("Effacer",(d,w)->{recherche="";statutFiltre="";urgence="";appliquerFiltre();}).setPositiveButton("Appliquer",(d,w)->{recherche=q.getText().toString().trim();statutFiltre=s.getSelectedItemPosition()==0?"":s.getSelectedItem().toString();appliquerFiltre();}).show();}
    private void exporter(){if(visibles.isEmpty()){Toast.makeText(this,"Aucun incident à exporter",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Exporter les incidents affichés ?").setMessage("Le PDF contient les descriptions et les lieux. Enregistre-le dans un emplacement privé. Les photos ne sont pas incluses.").setNegativeButton("Annuler",null).setPositiveButton("Exporter",(d,w)->{exportRows=new ArrayList<>(visibles);android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("application/pdf").putExtra(android.content.Intent.EXTRA_TITLE,"IncidentTrack-incidents.pdf");try{startActivityForResult(intent,EXPORT_PDF);}catch(Exception e){message(R.string.failure);}}).show();}
    @Override protected void onActivityResult(int req,int res,android.content.Intent data){super.onActivityResult(req,res,data);if(req==EXPORT_PDF&&res==RESULT_OK&&data!=null&&data.getData()!=null&&exportRows!=null&&role()!=null){final ArrayList<JSONObject> rows=exportRows;final android.net.Uri uri=data.getData();exportRows=null;request(()->{ExportIncidentsPdf.ecrire(this,uri,rows);return true;},ok->Toast.makeText(this,"PDF enregistré",Toast.LENGTH_LONG).show(),()->message(R.string.failure));}}
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state); state.putString("urgenceFiltre",urgence);state.putString("recherche",recherche);state.putString("statutFiltre",statutFiltre);
    }
}
