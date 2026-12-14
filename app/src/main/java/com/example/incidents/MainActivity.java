/*
 * Projet : Gestion des incidents
 * Fichier : MainActivity.java
 * Description : Accueil citoyen et observation du cycle de vie
 * Responsable(s) :
 * - Baoutoul Anouar
 */
package com.example.incidents;
import android.os.Bundle;
import android.widget.PopupMenu;
import android.util.Log;
public class MainActivity extends ListeActivity {
    int layout(){return R.layout.activity_main;}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);click(R.id.report,()->open(SignalementActivity.class));
        click(R.id.options,()->{
            PopupMenu menu=new PopupMenu(this,findViewById(R.id.options));
            menu.getMenu().add(0,1,0,R.string.refresh);
            if(!live()){menu.getMenu().add(0,2,1,R.string.map);
                menu.getMenu().add(0,3,2,R.string.notifications);}
            menu.setOnMenuItemClickListener(i->{
                switch(i.getItemId()){
                case 2:open(CarteIncidentsActivity.class);
                break;
                case 3:open(NotificationsActivity.class);
                break;
                default:refresh();
            }return true;
            });
            menu.show();
        });
    }
    @Override protected void onStart(){
        super.onStart();Log.d("IncidentsCycle","onStart");}
    @Override protected void onResume(){
        super.onResume();Log.d("IncidentsCycle","onResume");}
    @Override protected void onPause(){Log.d("IncidentsCycle","onPause");super.onPause();}
    @Override protected void onStop(){Log.d("IncidentsCycle","onStop");super.onStop();}
    @Override protected void onDestroy(){Log.d("IncidentsCycle","onDestroy");super.onDestroy();}
}
