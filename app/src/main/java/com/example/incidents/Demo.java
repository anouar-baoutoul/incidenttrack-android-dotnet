/*
- Projet : Gestion des incidents
- Fichier : Demo.java
- Description : Collection fictive et historique sur le téléphone
- Responsable(s) :
- - Talibi Adam
 */
package com.example.incidents;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.HashMap;
import org.json.*;
import java.util.UUID;

final class Demo {

    private final Database helper;
    private final HashMap<String, String> original = new HashMap<>();
    final JSONArray rows = new JSONArray();

    private static class Database extends SQLiteOpenHelper {

        private final Context context;

        Database(Context context) {
            super(context, "incidents-demo.db", null, 1);
            this.context = context;
        }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE incidents (id TEXT PRIMARY KEY NOT NULL, contenu TEXT NOT NULL)");
            SharedPreferences ancien = context.getSharedPreferences("incidents_g4", 0);
            try {
                JSONArray initial;
                if (ancien.contains("rows")) {
                    initial = new JSONArray(ancien.getString("rows", "[]"));
                } else {
                    initial = new JSONArray();
                    JSONObject a = nouveau("Lampadaire éteint", "Safi · centre", "Éclairage public", "Moyenne");
                    a.put("owner", "voisin").put("lat", 32.299).put("lon", -9.237);
                    JSONObject b = nouveau("Fuite sur la conduite", "Safi · avenue Hassan II", "Fuite d’eau", "Élevée");
                    b.put("lat", 32.293).put("lon", -9.232);
                    transition(b, "Validé");
                    transition(b, "Assigné");
                    initial.put(a).put(b);
                }
                for (int i = 0; i < initial.length(); i++) {
                    JSONObject row = initial.getJSONObject(i);
                    db.execSQL("INSERT INTO incidents VALUES (?,?)", new Object[]{row.getString("id"), row.toString()});
                }
            } catch (JSONException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            throw new IllegalStateException("Version de base inconnue");
        }
    }

    Demo(Context context) {
        helper = new Database(context.getApplicationContext());
        try (Cursor cursor = helper.getReadableDatabase().rawQuery("SELECT id, contenu FROM incidents ORDER BY rowid", null)) {
            while (cursor.moveToNext()) {
                String data = cursor.getString(1);
                rows.put(new JSONObject(data));
                original.put(cursor.getString(0), data);
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        } finally {
            helper.close();
        }
    }

    JSONObject create(String desc, String lieu, String cat, String urgence) throws JSONException {
        JSONObject row = nouveau(desc, lieu, cat, urgence);
        rows.put(row);
        return row;
    }

    private static JSONObject nouveau(String desc, String lieu, String cat, String urgence) throws JSONException {
        JSONObject r = new JSONObject()
                .put("id", UUID.randomUUID().toString())
                .put("description", desc)
                .put("localisation", lieu)
                .put("categorie", cat)
                .put("urgence", urgence)
                .put("owner", "citoyen")
                .put("created", System.currentTimeMillis())
                .put("history", new JSONArray());
        transition(r, "Signalé");
        return r;
    }

    static void transition(JSONObject r, String state) throws JSONException {
        r.put("etat", state);
        r.getJSONArray("history").put(state + " · " + java.text.DateFormat.getDateTimeInstance().format(new java.util.Date()));
        if ("Résolu".equals(state)) r.put("finished", System.currentTimeMillis());
    }

    JSONObject find(String id) {
        for (int i = 0; i < rows.length(); i++) {
            if (rows.optJSONObject(i).optString("id").equals(id)) return rows.optJSONObject(i);
        }
        return null;
    }

    void save() {
        SQLiteDatabase db = helper.getWritableDatabase();
        HashMap<String, String> changes = new HashMap<>();
        db.beginTransaction();
        try {
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.optJSONObject(i);
                String id = row.optString("id");
                String data = row.toString();
                if (data.equals(original.get(id))) continue;
                if (original.containsKey(id)) {
                    ContentValues values = new ContentValues();
                    values.put("contenu", data);
                    int updated = db.update("incidents", values, "id=? AND contenu=?", new String[]{id, original.get(id)});
                    if (updated != 1) throw new IllegalStateException("Incident modifié");
                } else {
                    db.execSQL("INSERT INTO incidents VALUES (?,?)", new Object[]{id, data});
                }
                changes.put(id, data);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
            helper.close();
        }
        original.putAll(changes);
    }
}