package com.example.incidents;
import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import org.json.JSONObject;
import java.io.OutputStream;
import java.util.List;
final class ExportIncidentsPdf {
    static void ecrire(Context ctx, Uri uri,List<JSONObject> rows) throws Exception {
        PdfDocument doc=new PdfDocument();
        try{
            Writer w=new Writer(doc);w.start();w.line("Liste filtrée · "+rows.size()+" incident(s)",false);w.line("Export local — photos exclues",false);w.gap();
            int n=0;for(JSONObject r:rows){w.line((++n)+". "+r.optString("description"),true);w.line("Lieu : "+r.optString("localisation"),false);w.line("État : "+ListeActivity.etat(r)+" | Urgence : "+r.optString("urgence","—"),false);w.line("Catégorie : "+r.optString("categorie","—"),false);w.gap();}
            w.finish();try(OutputStream stream=ctx.getContentResolver().openOutputStream(uri,"w")){if(stream==null)throw new java.io.IOException("Fichier indisponible");doc.writeTo(stream);}
        }finally{doc.close();}
    }
    private static final class Writer{
        final PdfDocument doc;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);PdfDocument.Page page;Canvas c;int pageNo=0;float y;
        Writer(PdfDocument doc){this.doc=doc;}
        void start(){page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,++pageNo).create());c=page.getCanvas();p.setColor(Color.rgb(23,50,71));c.drawRect(0,0,595,66,p);p.setColor(Color.WHITE);p.setTextSize(24);p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText("IncidentTrack",35,42,p);p.setTextSize(11);c.drawText("Page "+pageNo,500,42,p);y=92;}
        void finish(){doc.finishPage(page);page=null;}
        void ensure(){if(y>795){finish();start();}}
        void line(String text,boolean bold){p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);p.setTextSize(bold?13:12);p.setColor(Color.rgb(23,50,71));for(String line:text.replace('\r',' ').split("\n",-1)){String s=line;do{ensure();p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);p.setTextSize(bold?13:12);p.setColor(Color.rgb(23,50,71));int n=s.isEmpty()?0:Math.max(1,p.breakText(s,true,525,null));c.drawText(s.substring(0,n),35,y,p);y+=17;s=s.substring(n);}while(!s.isEmpty());}}
        void gap(){y+=10;}
    }
}
