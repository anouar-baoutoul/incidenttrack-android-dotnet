
/* Projet : Gestion des incidents | Responsable initial : Baoutoul Anouar */

package com.example.incidents;

import android.os.Bundle;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import org.json.*;

public class StatistiquesActivity extends Ecran {

    private LinearLayout charts;
    private final int[] colors = {
            0xff2563eb, 0xff7c3aed, 0xff0891b2, 0xffd97706,
            0xff059669, 0xffdc2626, 0xff64748b
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_statistiques);

        TextView info = findViewById(R.id.info);
        LinearLayout parent = (LinearLayout) info.getParent();

        charts = new LinearLayout(this);
        charts.setOrientation(LinearLayout.VERTICAL);
        parent.addView(charts, parent.indexOfChild(info) + 1, new LinearLayout.LayoutParams(-1, -2));

        click(R.id.back, this::finish);
        click(R.id.refresh, this::refresh);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (role() != null) refresh();
    }

    @Override
    void refresh() {
        ((TextView) findViewById(R.id.info)).setText(R.string.loading);
        ((TextView) findViewById(R.id.it_rate)).setText("—");
        ((ProgressBar) findViewById(R.id.it_rate_bar)).setProgress(0);
        charts.removeAllViews();

        request(
                () -> new IncidentApi().statistiques(),
                this::afficher,
                () -> ((TextView) findViewById(R.id.info)).setText(R.string.failure)
        );
    }

    private int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density + .5f);
    }

    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xff173247);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card(String title) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(16));
        l.setBackgroundResource(R.drawable.it_card_surface);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        charts.addView(l, p);
        l.addView(text(title, 18, true));
        return l;
    }

    private void afficher(JSONObject data) {
        long total = data.optLong("total"), res = data.optLong("resolus");
        int rate = total == 0 ? 0 : (int) Math.round(100.0 * res / total);

        ((TextView) findViewById(R.id.it_rate)).setText(total == 0 ? "Aucun incident" : rate + " % · " + res + " / " + total);
        ((ProgressBar) findViewById(R.id.it_rate_bar)).setProgress(rate);
        ((TextView) findViewById(R.id.info)).setText("Total : " + total + " incidents\nSource : ensemble des incidents enregistrés dans SQLite");

        charts.removeAllViews();

        JSONArray etats = data.optJSONArray("etats");
        LinearLayout box = card("Répartition par statut");

        if (etats != null && total > 0) {
            box.addView(new Anneau(etats, total), new LinearLayout.LayoutParams(-1, dp(200)));
            legend(box, etats);
        } else {
            box.addView(text("Aucune donnée", 14, false));
        }

        bars("Par catégorie", data.optJSONArray("categories"));
        bars("Par urgence", data.optJSONArray("urgences"));
        bars("Interventions affectées par technicien", data.optJSONArray("techniciens"));
    }

    private void legend(LinearLayout b, JSONArray a) {
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r == null) continue;

            TextView v = text("●  " + r.optString("nom") + " : " + r.optLong("nombre"), 15, false);
            v.setTextColor(colors[i % colors.length]);
            b.addView(v);
        }
    }

    private void bars(String title, JSONArray a) {
        LinearLayout b = card(title);
        if (a == null || a.length() == 0) {
            b.addView(text("Aucune donnée", 14, false));
            return;
        }

        long max = 1;
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r != null) max = Math.max(max, r.optLong("nombre"));
        }

        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.optJSONObject(i);
            if (r == null) continue;

            long n = r.optLong("nombre");
            TextView t = text(r.optString("nom") + " · " + n, 14, false);
            t.setPadding(0, dp(9), 0, dp(3));
            b.addView(t);

            ProgressBar p = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            p.setMax(1000);
            p.setProgress((int) Math.round(1000.0 * n / max));
            p.setProgressTintList(android.content.res.ColorStateList.valueOf(colors[i % colors.length]));
            b.addView(p, new LinearLayout.LayoutParams(-1, dp(10)));
        }
    }

    private final class Anneau extends View {

        final JSONArray rows;
        final long total;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Anneau(JSONArray a, long t) {
            super(StatistiquesActivity.this);
            rows = a;
            total = t;
            setContentDescription("Répartition des incidents par statut. Légende ci-dessous.");
        }

        protected void onDraw(Canvas c) {
            super.onDraw(c);

            float radius = Math.min(getWidth(), getHeight()) * .37f, x = getWidth() / 2f, y = getHeight() / 2f;
            RectF rect = new RectF(x - radius, y - radius, x + radius, y + radius);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(27));

            float angle = -90;
            for (int i = 0; i < rows.length(); i++) {
                JSONObject r = rows.optJSONObject(i);
                if (r == null) continue;

                float a = (float) (360.0 * r.optLong("nombre") / total);
                p.setColor(colors[i % colors.length]);
                c.drawArc(rect, angle, a, false, p);
                angle += a;
            }

            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff173247);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(dp(26));
            p.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText(Long.toString(total), x, y + dp(8), p);
        }
    }
}