/* Projet : Gestion des incidents | Responsable initial : Mguadda Yassine */
package com.example.incidents;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
abstract class Ecran extends Activity {
    String role(){ return IncidentApi.role(); }
    boolean live(){ return true; }
    void quitter(){IncidentApi.deconnexion();startActivity(new Intent(this,ConnexionActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));finish();}
    @Override protected void onResume(){super.onResume();if(role()==null&&!isFinishing())quitter();}
    void evenements(org.json.JSONArray a,String titre){StringBuilder s=new StringBuilder();for(int i=0;i<a.length();i++){org.json.JSONObject j=a.optJSONObject(i);if(j!=null)s.append(j.optString("description")).append(" — ").append(ListeActivity.etat(j)).append("\n").append(j.optString("date")).append("\n\n");}new AlertDialog.Builder(this).setTitle(titre).setMessage(s.length()==0?"Aucun événement enregistré.":s.toString()).setPositiveButton(android.R.string.ok,null).show();}
    Intent target(Class<?> c){ return new Intent(this,c).putExtra("role",role()).putExtra("live",live()); }
    void open(Class<?> c){ startActivity(target(c)); }
    void detail(String id){ startActivity(target(DetailIncidentActivity.class).putExtra("id",id)); }
    void click(int id,Runnable action){ findViewById(id).setOnClickListener(v->action.run()); }
    void refresh(){}
    void message(int id){ Toast.makeText(this,id,Toast.LENGTH_LONG).show(); }
    interface Success<T>{ void show(T data) throws Exception; }
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    <T> void request(Callable<T> call,Success<T> success,Runnable failure){
        executor.execute(()->{
            try {T value=call.call();runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                try{success.show(value);}catch(Exception e){failure.run();}
            });}catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){if(IncidentApi.role()==null)quitter();else failure.run();}});}
        });
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        IncidentApi.configurer(this);
        if(getActionBar()!=null)getActionBar().setDisplayHomeAsUpEnabled(true);
    }
    @Override public boolean onCreateOptionsMenu(Menu m){getMenuInflater().inflate(R.menu.navigation,m);m.add(0,9001,0,"Notifications");if("admin".equals(role())){m.add(0,9002,1,"Créer un technicien");m.add(0,9003,2,"Gérer les techniciens");}m.add(0,9004,3,"Carte GPS");return true;}
    @Override public boolean onPrepareOptionsMenu(Menu m){
        m.findItem(R.id.reload).setVisible(this instanceof ListeActivity || this instanceof DetailIncidentActivity || this instanceof StatistiquesActivity || this instanceof CarteIncidentsActivity);
        return super.onPrepareOptionsMenu(m);
    }
    @Override public boolean onOptionsItemSelected(MenuItem i){
        if(i.getItemId()==R.id.reload){refresh();return true;}
        if(i.getItemId()==R.id.switch_space){quitter();return true;}
        if(i.getItemId()==9001){request(()->new IncidentApi().notifications(),a->evenements(a,"Notifications"),()->message(R.string.failure));return true;}
        if(i.getItemId()==9002&&"admin".equals(role())){creerTechnicien();return true;}
        if(i.getItemId()==9003&&"admin".equals(role())){GestionTechniciens.afficher(this);return true;}
        if(i.getItemId()==9004){if(!(this instanceof CarteIncidentsActivity))open(CarteIncidentsActivity.class);return true;}
        if(i.getItemId()==android.R.id.home){finish();return true;}
        return super.onOptionsItemSelected(i);
    }
    private void creerTechnicien(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);EditText e=new EditText(this),p=new EditText(this);e.setHint("Email du technicien");e.setInputType(33);p.setHint("Mot de passe initial (12 caractères min.)");p.setInputType(129);l.addView(e);l.addView(p);new AlertDialog.Builder(this).setTitle("Créer un technicien").setView(l).setNegativeButton("Annuler",null).setPositiveButton("Créer",(d,w)->{String email=e.getText().toString().trim(),pass=p.getText().toString();request(()->{new IncidentApi().creerTechnicien(email,pass);return true;},ok->Toast.makeText(this,"Technicien créé",Toast.LENGTH_LONG).show(),()->message(R.string.failure));}).show();}
    @Override protected void onDestroy(){executor.shutdown();super.onDestroy();}
}
