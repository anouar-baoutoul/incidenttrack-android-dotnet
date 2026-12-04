/*
 * Projet : Gestion des incidents
 * Fichier : DetailIncidentActivity.java
 * Description : Détail, historique et actions autorisées dans la démonstration
 * Responsable(s) :
 * - Talibi Adam
 */
package com.example.incidents;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import org.json.*;
public class DetailIncidentActivity extends Ecran {
    LinearLayout actions; TextView info; Demo demo; JSONObject row; String key;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_detail_incident);
        actions=findViewById(R.id.actions);info=findViewById(R.id.info);click(R.id.back,this::finish);
        key=getIntent().getStringExtra("id");refresh();
    }
    void refresh(){
        if(live()){request(()->new IncidentApi().lire(key),this::show,()->info.setText(R.string.failure));}
        else {demo=new Demo(this);row=demo.find(key);if(row!=null)show(row);else finish();}
    }
    void show(JSONObject r){
        actions.removeAllViews();String state=r.optString("etat");
        StringBuilder text=new StringBuilder(r.optString("description")).append("\n").append(r.optString("localisation")).append("\n\n").append(state);
        for(String k:new String[]{"categorie","urgence"})if(!r.isNull(k))text.append(" · ").append(r.optString(k));
        if(live()){info.setText(text);return;}
        JSONArray history=r.optJSONArray("history");text.append("\n\n").append(getText(R.string.history));
        for(int i=0;i<history.length();i++)text.append("\n").append(history.optString(i));
        text.append("\n\n").append(getText(R.string.confirm_other)).append(" · ").append(r.optBoolean("confirmed")?1:0);
        if(r.has("grade"))text.append("\n★ ").append(r.optInt("grade")).append("/5 ").append(r.optString("comment"));
        info.setText(text);
        for(String k:new String[]{"photo","before","after"})if(!r.optString(k).isEmpty()){
            ImageView img=new ImageView(this);img.setAdjustViewBounds(true);img.setMaxHeight(480);img.setImageURI(Uri.parse(r.optString(k)));actions.addView(img);
        }
        if("admin".equals(role())){
            if("Signalé".equals(state)){step(R.string.validate,"Validé");step(R.string.reject,"Refusé");}
            if("Validé".equals(state))step(R.string.assign,"Assigné");
        }else if("tech".equals(role())){
            if("Assigné".equals(state))step(R.string.start,"En cours");
            if("En cours".equals(state)){step(R.string.resolve,"Résolu");button(R.string.before,()->photo(1));button(R.string.after,()->photo(2));}
        }else if("citoyen".equals(role())){
            if(!"citoyen".equals(r.optString("owner")) && !r.optBoolean("confirmed"))
                button(R.string.confirm_other,()->mutate(()->row.put("confirmed",true)));
            if("citoyen".equals(r.optString("owner")) && "Résolu".equals(state))
                button(R.string.rate,this::rate);
        }
    }
    void rate(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        RatingBar stars=new RatingBar(this);stars.setNumStars(5);stars.setStepSize(1);stars.setRating(row.optInt("grade",3));
        EditText comment=new EditText(this);comment.setText(row.optString("comment"));
        form.addView(stars,new LinearLayout.LayoutParams(-2,-2));form.addView(comment);
        new AlertDialog.Builder(this).setTitle(R.string.grade).setView(form).setNegativeButton(R.string.cancel,null)
          .setPositiveButton(android.R.string.ok,(d,w)->mutate(()->row.put("grade",Math.max(1,(int)stars.getRating())).put("comment",comment.getText().toString()))).show();
    }
    void photo(int req){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),req);}
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);if(res!=RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            mutate(()->row.put(req==1?"before":"after",uri.toString()));}catch(SecurityException e){message(R.string.photo_error);}
    }
    interface Edit{void apply()throws JSONException;}
    void mutate(Edit e){try{e.apply();demo.save();refresh();}catch(JSONException | IllegalStateException err){refresh();message(R.string.failure);}}
    void button(int label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(getColor(R.color.ink));b.setBackgroundResource(R.drawable.bg_button_secondary);b.setMinHeight((int)(50*getResources().getDisplayMetrics().density));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=(int)(6*getResources().getDisplayMetrics().density);actions.addView(b,lp);}
    void step(int label,String state){button(label,()->new AlertDialog.Builder(this).setMessage(R.string.action_confirm)
        .setNegativeButton(R.string.cancel,null).setPositiveButton(label,(d,w)->mutate(()->demo.transition(row,state))).show());}
}
