package com.example.objetsperdus.utils;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetPerdu;
import com.example.objetsperdus.ui.DetailObjetActivity;

/**
 * API Android native : notifications.
 * - confirmation d'une déclaration
 * - « Correspondance possible » quand un objet trouvé ressemble à un objet perdu
 * Un clic sur la notification ouvre le détail de l'objet (Intent explicite + PendingIntent).
 */
public final class NotificationHelper {

    private static final String CANAL_ID = "objets_perdus";

    private NotificationHelper() { }

    /** À appeler au démarrage : le canal est obligatoire depuis Android 8. */
    public static void creerCanal(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(CANAL_ID,
                    context.getString(R.string.canal_nom), NotificationManager.IMPORTANCE_DEFAULT);
            canal.setDescription(context.getString(R.string.canal_description));
            context.getSystemService(NotificationManager.class).createNotificationChannel(canal);
        }
    }

    public static void notifierDeclaration(Context context, ObjetPerdu o) {
        String titre = o.isPerdu() ? "Objet perdu déclaré" : "Objet trouvé déclaré";
        afficher(context, (int) o.getId(), titre, o.getTitre() + " – " + o.getLieu(), o.getId());
    }

    public static void notifierCorrespondance(Context context, ObjetPerdu nouveau, ObjetPerdu correspondant) {
        String texte = "« " + correspondant.getTitre() + " » ("
                + (correspondant.isPerdu() ? "perdu" : "trouvé") + " à " + correspondant.getLieu()
                + ") pourrait correspondre à « " + nouveau.getTitre() + " ».";
        // id négatif pour ne pas écraser la notification de déclaration
        afficher(context, (int) -correspondant.getId(), "Correspondance possible !", texte, correspondant.getId());
    }

    @SuppressLint("MissingPermission") // permission vérifiée juste en dessous
    private static void afficher(Context context, int notifId, String titre, String texte, long objetId) {
        // Android 13+ : il faut la permission POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(context, DetailObjetActivity.class);
        intent.putExtra(DetailObjetActivity.EXTRA_OBJET_ID, objetId);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CANAL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(titre)
                .setContentText(texte)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texte))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pi)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(notifId, builder.build());
    }
}
