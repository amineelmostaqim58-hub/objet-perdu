package com.example.objetsperdus.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Création / mise à jour de la base SQLite (persistance des données).
 * Singleton : une seule connexion partagée par toute l'application.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "objets_perdus.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "objets";
    public static final String COL_ID = "id";
    public static final String COL_TYPE = "type";
    public static final String COL_TITRE = "titre";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CATEGORIE = "categorie";
    public static final String COL_DATE = "date_objet";
    public static final String COL_LIEU = "lieu";
    public static final String COL_LAT = "latitude";
    public static final String COL_LON = "longitude";
    public static final String COL_CONTACT = "contact";
    public static final String COL_PHOTO = "photo_path";
    public static final String COL_RESTITUE = "restitue";
    public static final String COL_CREATION = "date_creation";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TYPE + " TEXT NOT NULL, "
                + COL_TITRE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_CATEGORIE + " TEXT, "
                + COL_DATE + " TEXT, "
                + COL_LIEU + " TEXT, "
                + COL_LAT + " REAL, "
                + COL_LON + " REAL, "
                + COL_CONTACT + " TEXT, "
                + COL_PHOTO + " TEXT, "
                + COL_RESTITUE + " INTEGER DEFAULT 0, "
                + COL_CREATION + " INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}
