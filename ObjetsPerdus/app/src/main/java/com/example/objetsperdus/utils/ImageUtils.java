package com.example.objetsperdus.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Gestion des photos : création de fichiers, copie depuis la galerie,
 * chargement redimensionné (évite les OutOfMemoryError) avec un petit cache.
 */
public final class ImageUtils {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private ImageUtils() { }

    /** Crée un fichier vide dans le dossier privé Pictures de l'application. */
    public static File creerFichierPhoto(Context context) throws IOException {
        File dossier = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dossier == null) throw new IOException("Stockage indisponible");
        if (!dossier.exists() && !dossier.mkdirs()) throw new IOException("Création du dossier impossible");
        String nom = "OBJ_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date()) + ".jpg";
        return new File(dossier, nom);
    }

    /** Copie l'image choisie dans la galerie vers le stockage de l'application (traitement long → thread secondaire). */
    public static File copierDepuisUri(Context context, Uri uri) throws IOException {
        File dest = creerFichierPhoto(context);
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) throw new IOException("Lecture de l'image impossible");
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
        }
        return dest;
    }

    /** Lecture rapide du cache seulement (utilisable sur le thread UI). */
    public static Bitmap depuisCache(String chemin, int largeur, int hauteur) {
        if (chemin == null) return null;
        return CACHE.get(chemin + "@" + largeur + "x" + hauteur);
    }

    /** Charge une image réduite à environ largeur x hauteur pixels. Renvoie null si absente.
     *  Décodage de fichier = traitement long → à appeler dans un thread secondaire. */
    public static Bitmap charger(String chemin, int largeur, int hauteur) {
        if (chemin == null) return null;
        String cle = chemin + "@" + largeur + "x" + hauteur;
        Bitmap enCache = CACHE.get(cle);
        if (enCache != null) return enCache;

        File f = new File(chemin);
        if (!f.exists()) return null;

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(chemin, opts);

        int echantillon = 1;
        while (opts.outWidth / (echantillon * 2) >= largeur && opts.outHeight / (echantillon * 2) >= hauteur) {
            echantillon *= 2;
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = echantillon;
        Bitmap b = BitmapFactory.decodeFile(chemin, opts);
        if (b != null) CACHE.put(cle, b);
        return b;
    }

    public static void supprimer(String chemin) {
        if (chemin == null) return;
        CACHE.evictAll();
        //noinspection ResultOfMethodCallIgnored
        new File(chemin).delete();
    }
}
