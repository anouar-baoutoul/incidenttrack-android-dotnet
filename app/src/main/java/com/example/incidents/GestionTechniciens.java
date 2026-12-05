package com.example.incidents;
import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
final class GestionTechniciens {
    static void afficher(Ecran e){e.request(()->new IncidentApi().gestionTechniciens(),a->{
        if(a.length()==0){new AlertDialog.Builder(e).setTitle("Techniciens").setMessage("Aucun compte. Utilisez Créer un technicien.").setPositiveButton("OK",null).show();return;}
        String[] labels=new String[a.length()];for(int i=0;i<a.length();i++){JSONObject u=a.getJSONObject(i);labels[i]=u.optString("email")+" · "+(u.optBoolean("actif",true)?"Actif":"Désactivé");}
        new AlertDialog.Builder(e).setTitle("Gestion des techniciens").setItems(labels,(d,w)->choisir(e,a.optJSONObject(w))).setNegativeButton("Fermer",null).show();
    },()->e.message(R.string.failure));}
    private static void choisir(Ecran e,JSONObject u){if(u==null)return;String id=u.optString("id");boolean actif=u.optBoolean("actif",true);
        new AlertDialog.Builder(e).setTitle(u.optString("email")).setItems(new String[]{actif?"Désactiver le compte":"Réactiver le compte","Réinitialiser le mot de passe"},(d,w)->{
            if(w==0)new AlertDialog.Builder(e).setTitle("Confirmer ?").setMessage(actif?"Les sessions seront révoquées. Un compte avec une intervention active ne peut pas être désactivé.":"Le technicien pourra se reconnecter.").setNegativeButton("Annuler",null).setPositiveButton("Confirmer",(x,y)->e.request(()->{new IncidentApi().activerTechnicien(id,!actif);return true;},ok->afficher(e),()->Toast.makeText(e,"Opération refusée : vérifier les interventions actives et actualiser.",Toast.LENGTH_LONG).show())).show();
            else reset(e,id);
        }).setNegativeButton("Retour",(d,w)->afficher(e)).show();}
    private static void reset(Ecran e,String id){EditText p=new EditText(e);p.setInputType(129);p.setHint("Nouveau mot de passe (12 caractères min.)");
        AlertDialog d=new AlertDialog.Builder(e).setTitle("Réinitialiser le mot de passe").setView(p).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",null).create();d.show();d.getButton(-1).setOnClickListener(v->{String pass=p.getText().toString();if(pass.length()<12||pass.length()>128){p.setError("12 à 128 caractères");return;}p.setText("");d.dismiss();e.request(()->{new IncidentApi().resetTechnicien(id,pass);return true;},ok->{Toast.makeText(e,"Mot de passe modifié. Sessions révoquées.",Toast.LENGTH_LONG).show();afficher(e);},()->e.message(R.string.failure));});}
}
