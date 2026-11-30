package com.example.objetsperdus.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Multithreading : un pool de threads secondaires pour les traitements longs
 * (base de données, réseau, fichiers) et un Handler pour revenir sur le thread UI.
 *
 * Utilisation :
 *   AppExecutors.arrierePlan(() -> {
 *       ... traitement long ...
 *       AppExecutors.surUi(() -> ... mise à jour de l'interface ...);
 *   });
 */
public final class AppExecutors {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AppExecutors() { }

    public static void arrierePlan(Runnable tache) {
        POOL.execute(tache);
    }

    public static void surUi(Runnable tache) {
        MAIN.post(tache);
    }
}
