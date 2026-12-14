/* Projet : Gestion des incidents | Responsable initial : Mguadda Yassine */
package com.example.incidents;
public class InterventionsActivity extends ListeActivity {
    int layout(){return R.layout.activity_interventions;}
    boolean include(org.json.JSONObject r)
    {
        return java.util.Arrays.asList("Assigné","En cours","À valider","Résolu").contains(r.optString("etat"));}
}
