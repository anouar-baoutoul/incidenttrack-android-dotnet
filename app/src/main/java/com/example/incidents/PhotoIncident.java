/* Projet : Gestion des incidents | Responsable initial : Baoutoul Anouar */


package com.example.incidents;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.util.Base64;
import android.widget.ImageView;
import java.io.*;

final class PhotoIncident {

    private PhotoIncident() {
    }

    static void choisir(Activity a, int req) {
        a.startActivityForResult(
                new Intent(Intent.ACTION_GET_CONTENT)
                        .setType("image/*")
                        .addCategory(Intent.CATEGORY_OPENABLE),
                req
        );
    }

    static void camera(Activity a, int req) {
        a.startActivityForResult(
                new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
                req
        );
    }

    static String encoder(Activity a, Intent data) throws Exception {
        Bitmap b = null;
        Uri uri = data.getData();

        if (uri != null) {
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inJustDecodeBounds = true;

            try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, opt);
            }

            if (opt.outWidth <= 0 || opt.outHeight <= 0) {
                throw new IOException("Image invalide");
            }

            opt.inSampleSize = 1;
            while (Math.max(opt.outWidth, opt.outHeight) / opt.inSampleSize > 1800) {
                opt.inSampleSize *= 2;
            }

            opt.inJustDecodeBounds = false;
            try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                b = BitmapFactory.decodeStream(in, null, opt);
            }
        } else if (data.getExtras() != null && data.getExtras().get("data") instanceof Bitmap) {
            b = (Bitmap) data.getExtras().get("data");
        }

        if (b == null) {
            throw new IOException("Image indisponible");
        }

        int max = Math.max(b.getWidth(), b.getHeight());
        if (max > 1280) {
            b = Bitmap.createScaledBitmap(
                    b,
                    Math.max(1, b.getWidth() * 1280 / max),
                    Math.max(1, b.getHeight() * 1280 / max),
                    true
            );
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int quality = 85; quality >= 35; quality -= 10) {
            out.reset();
            if (!b.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                throw new IOException("Compression impossible");
            }
            if (out.size() <= 1_000_000) {
                break;
            }
        }

        if (out.size() > 1_000_000) {
            throw new IOException("Image trop grande");
        }

        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    static String stocker(Activity a, String base64) throws IOException {
        File f = File.createTempFile("preuve-", ".jpg", a.getCacheDir());
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(Base64.decode(base64, Base64.DEFAULT));
        }
        return f.getAbsolutePath();
    }

    static String lire(String path) throws IOException {
        if (path == null) {
            return null;
        }

        File f = new File(path);
        if (!f.isFile() || f.length() > 1_000_000) {
            throw new IOException("Photo indisponible");
        }

        try (InputStream in = new FileInputStream(f);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) != -1) {
                out.write(b, 0, n);
            }
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        }
    }

    static void afficher(ImageView v, String base64) {
        if (base64 == null) {
            return;
        }

        try {
            byte[] b = Base64.decode(base64, Base64.DEFAULT);
            v.setImageBitmap(BitmapFactory.decodeByteArray(b, 0, b.length));
        } catch (IllegalArgumentException ignored) {
        }
    }
}