/* Projet : Gestion des incidents | Responsable initial : Talibi Adam */
package com.example.incidents;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.widget.*;
import org.json.*;
import java.io.File;

public class DetailIncidentActivity extends Ecran {
    private LinearLayout actions;private TextView info;private String key;private JSONObject row,preuves;
    private boolean pending;private String afterPath,commentaire="";private EditText edit;
    @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_detail_incident);
        actions=findViewById(R.id.actions);info=findViewById(R.id.info);click(R.id.back,this::finish);key=getIntent().getStringExtra("id");
        if(b!=null){afterPath=b.getString("afterPath");commentaire=b.getString("commentaire","");}refresh();}
    private void garderCommentaire(){if(edit!=null)commentaire=edit.getText().toString();}
    @Override void refresh(){if(pending)return;garderCommentaire();pending=true;edit=null;actions.removeAllViews();info.setText(R.string.loading);
        request(()->{IncidentApi api=new IncidentApi();return new JSONObject().put("incident",api.lire(key)).put("preuves",api.preuves(key));},r->{pending=false;row=r.getJSONObject("incident");preuves=r.getJSONObject("preuves");show();},()->{pending=false;info.setText(R.string.failure);});}
    private String preuve(String k){return preuves.isNull(k)?null:preuves.optString(k,null);}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private void label(String t){TextView v=new TextView(this);v.setText(t);v.setTextSize(16);v.setTextColor(Color.parseColor("#173247"));v.setPadding(0,dp(14),0,dp(6));actions.addView(v);}
    private void image(String title,String data){if(data==null)return;label(title);ImageView v=new ImageView(this);v.setContentDescription(title);v.setAdjustViewBounds(true);v.setMaxHeight(dp(260));PhotoIncident.afficher(v,data);actions.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void show(){actions.removeAllViews();edit=null;String state=ListeActivity.etat(row);
        info.setText(row.optString("description")+"\n"+row.optString("localisation")+"\n\n"+state+" · "+row.optString("categorie","")+" · "+row.optString("urgence",""));
        image("Photo du citoyen",preuve("photoCitoyen"));
        button("Historique du signalement",()->request(()->new IncidentApi().historique(key),a->evenements(a,"Historique"),()->message(R.string.failure)));
        boolean admin="admin".equals(role()),tech="tech".equals(role());
        if(admin||tech){image("Photo avant",preuve("photoAvant"));if("À valider".equals(state)||"Résolu".equals(state)){image("Photo après",preuve("photoApres"));if(preuve("commentaire")!=null)label("Commentaire : "+preuve("commentaire"));}}
        if(admin){if("Signalé".equals(state)){step("Valider le signalement","Validé");step("Refuser le signalement","Refusé");}
            if(!row.optBoolean("affecte") && ("Validé".equals(state)||"Assigné".equals(state)||"En cours".equals(state)))button("Affecter un technicien",this::affecter);
            if("À valider".equals(state)&&preuve("photoAvant")!=null&&preuve("photoApres")!=null){button("Valider la résolution",()->confirm("Confirmer la réparation ?",()->{new IncidentApi().valider(key,true);return true;}));button("Retourner au technicien",()->confirm("Retourner cette intervention ?",()->{new IncidentApi().valider(key,false);return true;}));}}
        if(tech){if("Assigné".equals(state)||"En cours".equals(state)){
            if(preuve("photoAvant")==null||"Assigné".equals(state)){label("Preuve avant réparation");button("Photo avant",()->pick(1));}
            if("Assigné".equals(state)&&preuve("photoAvant")!=null)step("Démarrer l'intervention","En cours");
            if("En cours".equals(state)){label("Preuve après réparation");button("Photo après",()->pick(2));if(afterPath!=null){ImageView v=new ImageView(this);v.setAdjustViewBounds(true);v.setMaxHeight(dp(260));v.setContentDescription("Photo après sélectionnée");v.setImageURI(android.net.Uri.fromFile(new File(afterPath)));actions.addView(v,new LinearLayout.LayoutParams(-1,-2));}
                edit=new EditText(this);edit.setHint("Décrivez les travaux réalisés");edit.setText(commentaire);edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});actions.addView(edit,new LinearLayout.LayoutParams(-1,-2));
                button("Envoyer pour validation",()->{garderCommentaire();if(preuve("photoAvant")==null||afterPath==null||commentaire.trim().isEmpty()){Toast.makeText(this,"Les deux photos et le commentaire sont obligatoires.",Toast.LENGTH_LONG).show();return;}String path=afterPath,c=commentaire.trim();confirm("Envoyer les preuves ?",()->{new IncidentApi().soumettre(key,PhotoIncident.lire(path),c);return true;});});}
        }else if("À valider".equals(state))label("Dossier envoyé. En attente de validation administrateur.");}
    }
    private void affecter(){request(()->new IncidentApi().techniciens(),a->{if(a.length()==0){new AlertDialog.Builder(this).setMessage("Créez d’abord un compte technicien dans le menu administrateur.").setPositiveButton("OK",null).show();return;}String[] noms=new String[a.length()],ids=new String[a.length()];for(int i=0;i<a.length();i++){JSONObject u=a.getJSONObject(i);noms[i]=u.getString("email");ids[i]=u.getString("id");}new AlertDialog.Builder(this).setTitle("Choisir un technicien").setItems(noms,(d,w)->confirm("Confirmer l’affectation à "+noms[w]+" ?",()->{new IncidentApi().affecter(key,ids[w]);return true;})).setNegativeButton("Annuler",null).show();},()->message(R.string.failure));}
    private void pick(int kind){if(pending)return;garderCommentaire();new AlertDialog.Builder(this).setTitle(kind==1?"Photo avant":"Photo après").setItems(new String[]{"Choisir dans la galerie","Prendre une photo"},(d,w)->{try{if(w==0)PhotoIncident.choisir(this,kind);else PhotoIncident.camera(this,kind+10);}catch(Exception e){message(R.string.photo_error);}}).show();}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null||pending)return;int kind=req>10?req-10:req;if(kind!=1&&kind!=2)return;garderCommentaire();pending=true;actions.removeAllViews();edit=null;
        request(()->{String encoded=PhotoIncident.encoder(this,data);if(kind==1){new IncidentApi().photoAvant(key,encoded);return "";}return PhotoIncident.stocker(this,encoded);},p->{pending=false;if(kind==2){if(afterPath!=null)new File(afterPath).delete();afterPath=p;}refresh();},()->{pending=false;message(R.string.photo_error);refresh();});}
    private void step(String label,String state){button(label,()->confirm("Confirmer cette modification ?",()->{new IncidentApi().changerEtat(key,state);return true;}));}
    private void confirm(String text,java.util.concurrent.Callable<Boolean> call){new AlertDialog.Builder(this).setMessage(text).setNegativeButton(R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->mutate(call)).show();}
    private void mutate(java.util.concurrent.Callable<Boolean> call){if(pending)return;garderCommentaire();pending=true;edit=null;actions.removeAllViews();info.setText(R.string.loading);request(call,ok->{pending=false;refresh();},()->{pending=false;message(R.string.failure);refresh();});}
    private void button(String label,Runnable run){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setMinHeight(dp(50));b.setTextColor(getColor(R.color.ink));b.setBackgroundResource(R.drawable.bg_button_secondary);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(8);actions.addView(b,p);b.setOnClickListener(v->run.run());}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);garderCommentaire();b.putString("afterPath",afterPath);b.putString("commentaire",commentaire);}
}
