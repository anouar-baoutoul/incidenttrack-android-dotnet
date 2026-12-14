/*
- Projet : Gestion des incidents
- Fichier : NotificationsActivity.java
- Description : Changements d’état des signalements du citoyen
- Responsable(s) :
- - Mguadda Yassine
 */
package com.example.incidents;

public class NotificationsActivity extends ListeActivity {

    int layout() {
        return R.layout.activity_notifications;
    }

    boolean include(org.json.JSONObject r) {
        return "citoyen".equals(r.optString("owner")) && r.optJSONArray("history").length() > 1;
    }
}