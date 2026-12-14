/*
 * Projet : Gestion des incidents
 * Fichier : AdministrationActivity.java
 * Description : Liste à traiter et accès aux statistiques
 * Responsable(s) :
 * - Mguadda Yassine
 */
package com.example.incidents;
public class AdministrationActivity extends ListeActivity {
    int layout(){
        return R.layout.activity_administration;
    }
    @Override protected void onCreate(android.os.Bundle b){
        super.onCreate(b);
        click(R.id.stats,()->open(StatistiquesActivity.class));
    }
}
