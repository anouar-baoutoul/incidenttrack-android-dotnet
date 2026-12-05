/*
 * Projet : Gestion des incidents
 * Fichier : InterventionsActivity.java
 * Description : Interventions affectées au profil technicien de démonstration
 * Responsable(s) :
 * - Mguadda Yassine
 */
package com.example.incidents;
public class InterventionsActivity extends ListeActivity {
    int layout(){return R.layout.activity_interventions;}
    boolean include(org.json.JSONObject r){return java.util.Arrays.asList("Assigné","En cours","Résolu").contains(r.optString("etat"));}
}
