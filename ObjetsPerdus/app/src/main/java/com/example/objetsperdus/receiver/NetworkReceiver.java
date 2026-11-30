package com.example.objetsperdus.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

/**
 * BroadcastReceiver : écoute les changements de connectivité réseau.
 * Il est enregistré dynamiquement (onResume / onPause) par les activités
 * qui affichent un bandeau « Hors connexion » et désactivent la recherche d'adresse.
 */
public class NetworkReceiver extends BroadcastReceiver {

    public interface Ecouteur {
        void onConnexionChangee(boolean connecte);
    }

    private final Ecouteur ecouteur;

    public NetworkReceiver(Ecouteur ecouteur) {
        this.ecouteur = ecouteur;
    }

    @SuppressWarnings("deprecation")
    public static IntentFilter filtre() {
        return new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ecouteur != null) {
            ecouteur.onConnexionChangee(estConnecte(context));
        }
    }

    @SuppressWarnings("deprecation")
    public static boolean estConnecte(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }
}
