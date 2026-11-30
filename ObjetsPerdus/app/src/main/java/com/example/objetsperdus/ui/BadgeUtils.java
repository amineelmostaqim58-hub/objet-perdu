package com.example.objetsperdus.ui;

import android.widget.TextView;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetPerdu;

/** Affiche le badge PERDU / TROUVÉ / RESTITUÉ avec la bonne couleur. */
final class BadgeUtils {

    private BadgeUtils() { }

    static void appliquer(TextView badge, ObjetPerdu o) {
        if (o.isRestitue()) {
            badge.setText(R.string.badge_restitue);
            badge.setBackgroundResource(R.drawable.badge_restitue);
        } else if (o.isPerdu()) {
            badge.setText(R.string.badge_perdu);
            badge.setBackgroundResource(R.drawable.badge_perdu);
        } else {
            badge.setText(R.string.badge_trouve);
            badge.setBackgroundResource(R.drawable.badge_trouve);
        }
    }
}
