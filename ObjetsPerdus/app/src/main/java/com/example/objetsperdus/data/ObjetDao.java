package com.example.objetsperdus.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import static com.example.objetsperdus.data.DatabaseHelper.*;

/**
 * CRUD sur la table « objets ».
 * Ces méthodes font des accès disque : elles doivent être appelées
 * depuis un thread secondaire (voir AppExecutors), jamais depuis le thread UI.
 */
public class ObjetDao {

    private final DatabaseHelper helper;

    public ObjetDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    // ---------- CREATE ----------
    public long inserer(ObjetPerdu o) {
        o.setDateCreation(System.currentTimeMillis());
        long id = helper.getWritableDatabase().insert(TABLE, null, toValues(o));
        o.setId(id);
        return id;
    }

    // ---------- READ ----------
    public ObjetPerdu getParId(long id) {
        try (Cursor c = helper.getReadableDatabase().query(TABLE, null,
                COL_ID + " = ?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    /**
     * Recherche par mot-clé (titre, description, lieu, catégorie) et filtre par type.
     *
     * @param motCle texte recherché, vide = tout
     * @param type   ObjetPerdu.TYPE_PERDU, TYPE_TROUVE ou null pour tous
     */
    public List<ObjetPerdu> rechercher(String motCle, String type) {
        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();

        if (type != null) {
            where.append(" AND ").append(COL_TYPE).append(" = ?");
            args.add(type);
        }
        if (motCle != null && !motCle.trim().isEmpty()) {
            String like = "%" + motCle.trim() + "%";
            where.append(" AND (").append(COL_TITRE).append(" LIKE ? OR ")
                    .append(COL_DESCRIPTION).append(" LIKE ? OR ")
                    .append(COL_LIEU).append(" LIKE ? OR ")
                    .append(COL_CATEGORIE).append(" LIKE ?)");
            args.add(like); args.add(like); args.add(like); args.add(like);
        }

        List<ObjetPerdu> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(TABLE, null, where.toString(),
                args.toArray(new String[0]), null, null,
                COL_RESTITUE + " ASC, " + COL_CREATION + " DESC")) {
            while (c.moveToNext()) {
                liste.add(fromCursor(c));
            }
        }
        return liste;
    }

    /** Objets non restitués, du type opposé et de la même catégorie : candidats à une correspondance. */
    public List<ObjetPerdu> candidatsCorrespondance(ObjetPerdu o) {
        String typeOppose = o.isPerdu() ? ObjetPerdu.TYPE_TROUVE : ObjetPerdu.TYPE_PERDU;
        List<ObjetPerdu> liste = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(TABLE, null,
                COL_TYPE + " = ? AND " + COL_CATEGORIE + " = ? AND " + COL_RESTITUE + " = 0 AND " + COL_ID + " != ?",
                new String[]{typeOppose, o.getCategorie(), String.valueOf(o.getId())},
                null, null, COL_CREATION + " DESC")) {
            while (c.moveToNext()) {
                liste.add(fromCursor(c));
            }
        }
        return liste;
    }

    // ---------- UPDATE ----------
    public int modifier(ObjetPerdu o) {
        return helper.getWritableDatabase().update(TABLE, toValues(o),
                COL_ID + " = ?", new String[]{String.valueOf(o.getId())});
    }

    // ---------- DELETE ----------
    public int supprimer(long id) {
        return helper.getWritableDatabase().delete(TABLE,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    // ---------- Conversion ----------
    private ContentValues toValues(ObjetPerdu o) {
        ContentValues v = new ContentValues();
        v.put(COL_TYPE, o.getType());
        v.put(COL_TITRE, o.getTitre());
        v.put(COL_DESCRIPTION, o.getDescription());
        v.put(COL_CATEGORIE, o.getCategorie());
        v.put(COL_DATE, o.getDateObjet());
        v.put(COL_LIEU, o.getLieu());
        v.put(COL_LAT, o.getLatitude());
        v.put(COL_LON, o.getLongitude());
        v.put(COL_CONTACT, o.getContact());
        v.put(COL_PHOTO, o.getPhotoPath());
        v.put(COL_RESTITUE, o.isRestitue() ? 1 : 0);
        v.put(COL_CREATION, o.getDateCreation());
        return v;
    }

    private ObjetPerdu fromCursor(Cursor c) {
        ObjetPerdu o = new ObjetPerdu();
        o.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        o.setType(c.getString(c.getColumnIndexOrThrow(COL_TYPE)));
        o.setTitre(c.getString(c.getColumnIndexOrThrow(COL_TITRE)));
        o.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));
        o.setCategorie(c.getString(c.getColumnIndexOrThrow(COL_CATEGORIE)));
        o.setDateObjet(c.getString(c.getColumnIndexOrThrow(COL_DATE)));
        o.setLieu(c.getString(c.getColumnIndexOrThrow(COL_LIEU)));
        int iLat = c.getColumnIndexOrThrow(COL_LAT);
        int iLon = c.getColumnIndexOrThrow(COL_LON);
        o.setLatitude(c.isNull(iLat) ? null : c.getDouble(iLat));
        o.setLongitude(c.isNull(iLon) ? null : c.getDouble(iLon));
        o.setContact(c.getString(c.getColumnIndexOrThrow(COL_CONTACT)));
        o.setPhotoPath(c.getString(c.getColumnIndexOrThrow(COL_PHOTO)));
        o.setRestitue(c.getInt(c.getColumnIndexOrThrow(COL_RESTITUE)) == 1);
        o.setDateCreation(c.getLong(c.getColumnIndexOrThrow(COL_CREATION)));
        return o;
    }
}
