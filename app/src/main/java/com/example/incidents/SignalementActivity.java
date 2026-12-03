/*
 * Projet : Gestion des incidents
 * Fichier : SignalementActivity.java
 * Description : Formulaire, photo, localisation et enregistrement
 * Responsable(s) :
 * - Baoutoul Anouar
 */
package com.example.incidents;
import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
public class SignalementActivity extends Ecran {
    EditText description,lieu;
    String photo="", gpsText="";
    double lat,lon;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);setContentView(R.layout.activity_signalement);
        description=findViewById(R.id.description);
        lieu=findViewById(R.id.location);
        if(b!=null){photo=b.getString("photo","");gpsText=b.getString("gps","");
            lat=b.getDouble("lat");
            lon=b.getDouble("lon");preview();
        }
        for(int id:new int[]{R.id.camera,R.id.photo,R.id.preview})
            if(live())findViewById(id).setVisibility(View.GONE);
        click(R.id.photo,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),1));
        click(R.id.camera,()->{try{startActivityForResult(new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),2);}
            catch(ActivityNotFoundException e){message(R.string.photo_error);
        }});
        click(R.id.gps,this::gps);
        click(R.id.send,this::confirm);
        ((TextView)findViewById(R.id.info)).setText(live()?R.string.source_live:R.string.source_demo);
    }
    void preview(){if(!photo.isEmpty()){ImageView v=findViewById(R.id.preview);v.setImageURI(Uri.parse(photo));v.setVisibility(View.VISIBLE);}}
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);if(result!=RESULT_OK || data==null)return;
        try {
            if(req==1 && data.getData()!=null){Uri uri=data.getData();getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);photo=uri.toString();}
            if(req==2 && data.getExtras()!=null){
                Bitmap image=(Bitmap)data.getExtras().get("data");if(image==null)return;
                File file=File.createTempFile("incident-",".jpg",getFilesDir());
                try(OutputStream out=new FileOutputStream(file)){
                    image.compress(Bitmap.CompressFormat.JPEG,90,out);
                }
                photo=Uri.fromFile(file).toString();
            }
            preview();
        } catch(Exception e){
            message(R.string.photo_error);}
    }
    void gps(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},3);
            return;
        }
        LocationManager manager=(LocationManager)getSystemService(LOCATION_SERVICE);
        Location best=null;
        for(String provider:manager.getProviders(true)){
            try{Location p=manager.getLastKnownLocation(provider);
                if(p!=null && (best==null || p.getTime()>best.getTime()))best=p;
            }
            catch(SecurityException ignored){

            }
        }
        if(best==null){message(R.string.no_gps);
            return;
        }
        lat=best.getLatitude();lon=best.getLongitude();
        gpsText=lat+", "+lon;lieu.setText(gpsText);
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] g){
        super.onRequestPermissionsResult(req,p,g);if(req==3 && g.length>0 && g[0]==PackageManager.PERMISSION_GRANTED)gps();else message(R.string.no_gps);
    }
    void confirm(){
        String d=description.getText().toString().trim(), l=lieu.getText().toString().trim();
        if(d.isEmpty()){description.setError(getString(R.string.required));return;}
        if(l.isEmpty()){lieu.setError(getString(R.string.required));return;}
        String c=((Spinner)findViewById(R.id.category)).getSelectedItem().toString();
        String u=((Spinner)findViewById(R.id.priority)).getSelectedItem().toString();
        new AlertDialog.Builder(this).setMessage(R.string.confirm).setNegativeButton(R.string.cancel,null)
          .setPositiveButton(R.string.send,(dialog,which)->{
            if(live()){
                findViewById(R.id.send).setEnabled(false);
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED);
                request(()->new IncidentApi().creer(d,l,c,u),r->{message(R.string.saved);finish();},()->{
                    setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    findViewById(R.id.send).setEnabled(true);message(R.string.failure);});
            }else{
                try{Demo demo=new Demo(this);JSONObject row=demo.create(d,l,c,u);row.put("photo",photo);
                    if(l.equals(gpsText))row.put("lat",lat).put("lon",lon);
                    demo.save();message(R.string.saved);finish();
                }catch(JSONException e){message(R.string.failure);}
            }
          }).show();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("photo",photo);b.putString("gps",gpsText);b.putDouble("lat",lat);b.putDouble("lon",lon);}
}
