/*
 * Projet : Gestion des incidents
 * Fichier : Ecran.java
 * Description : Navigation, barre de titre et appels réseau asynchrones
 * Responsable(s) :
 * - Mguadda Yassine
 */
package com.example.incidents;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
abstract class Ecran extends Activity {
    String role(){
        return getIntent().getStringExtra("role");
    }
    boolean live(){
        return "live".equals(role());
    }
    Intent target(Class<?> c){
        return new Intent(this,c).putExtra("role",role());
    }
    void open(Class<?> c){
        startActivity(target(c));
    }
    void detail(String id){
        startActivity(target(DetailIncidentActivity.class).putExtra("id",id));
    }
    void click(int id,Runnable action){findViewById(id).setOnClickListener(v->action.run());
    }
    void refresh(){

    }
    void message(int id){
        Toast.makeText(this,id,Toast.LENGTH_LONG).show();
    }
    interface Success<T>{
        void show(T data) throws Exception;
    }
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    <T> void request(Callable<T> call,Success<T> success,Runnable failure){
        executor.execute(()->{
            try {T value=call.call();runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                try{success.show(value);}catch(Exception e){failure.run();}
            });}catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())failure.run();});}
        });
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        if(getActionBar()!=null)getActionBar().setDisplayHomeAsUpEnabled(true);
    }
    @Override public boolean onCreateOptionsMenu(Menu m){
        getMenuInflater().inflate(R.menu.navigation,m);
        return true;
    }
    @Override public boolean onPrepareOptionsMenu(Menu m){
        m.findItem(R.id.reload).setVisible(this instanceof ListeActivity || this instanceof DetailIncidentActivity || this instanceof StatistiquesActivity);
        return super.onPrepareOptionsMenu(m);
    }
    @Override public boolean onOptionsItemSelected(MenuItem i){
        if(i.getItemId()==R.id.reload){
            refresh();
            return true;
        }
        if(i.getItemId()==R.id.switch_space){
            startActivity(new Intent(this,ConnexionActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
            return true;
        }
        if(i.getItemId()==android.R.id.home){
            finish();
            return true;
        }
        return super.onOptionsItemSelected(i);
    }
    @Override protected void onDestroy(){executor.shutdown();super.onDestroy();}
}
