/*
 * Projet : Gestion des incidents
 * Fichier : ConnexionActivity.java
 * Description : Sélection de la source de données et du rôle de démonstration
 * Responsable(s) :
 * - Talibi Adam
 */
package com.example.incidents;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
public class ConnexionActivity extends Activity {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_connexion);
        bind(R.id.citizen,"citoyen",MainActivity.class);bind(R.id.live,"live",MainActivity.class);
        bind(R.id.manager,"admin",AdministrationActivity.class);bind(R.id.technician,"tech",InterventionsActivity.class);
    }
    void bind(int id,String role,Class<?> c){findViewById(id).setOnClickListener(v->startActivity(new Intent(this,c).putExtra("role",role)));}
}
