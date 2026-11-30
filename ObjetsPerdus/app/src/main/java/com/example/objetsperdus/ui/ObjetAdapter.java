package com.example.objetsperdus.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetPerdu;
import com.example.objetsperdus.utils.AppExecutors;
import com.example.objetsperdus.utils.ImageUtils;

import java.util.List;

/**
 * Adaptateur personnalisé (hérite d'ArrayAdapter) pour la ListView de MainActivity.
 * Utilise le patron ViewHolder pour recycler les vues ; les miniatures sont
 * décodées dans un thread secondaire.
 */
public class ObjetAdapter extends ArrayAdapter<ObjetPerdu> {

    private static final int TAILLE_MINIATURE = 160; // pixels

    private final LayoutInflater inflater;

    public ObjetAdapter(@NonNull Context context, @NonNull List<ObjetPerdu> objets) {
        super(context, 0, objets);
        inflater = LayoutInflater.from(context);
    }

    static class ViewHolder {
        ImageView ivMiniature;
        TextView tvTitre, tvCategorie, tvLieuDate, tvBadge;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_objet, parent, false);
            h = new ViewHolder();
            h.ivMiniature = convertView.findViewById(R.id.ivMiniature);
            h.tvTitre = convertView.findViewById(R.id.tvTitre);
            h.tvCategorie = convertView.findViewById(R.id.tvCategorie);
            h.tvLieuDate = convertView.findViewById(R.id.tvLieuDate);
            h.tvBadge = convertView.findViewById(R.id.tvBadge);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        ObjetPerdu o = getItem(position);
        if (o == null) return convertView;

        h.tvTitre.setText(o.getTitre());
        h.tvCategorie.setText(o.getCategorie());
        h.tvLieuDate.setText(o.getLieu() + " • " + o.getDateObjet());
        BadgeUtils.appliquer(h.tvBadge, o);
        afficherMiniature(h.ivMiniature, o.getPhotoPath());
        return convertView;
    }

    private void afficherMiniature(ImageView iv, String chemin) {
        iv.setTag(chemin); // pour ignorer un résultat arrivé après le recyclage de la vue
        if (chemin == null) {
            iv.setImageResource(R.drawable.ic_launcher);
            return;
        }
        Bitmap cache = ImageUtils.depuisCache(chemin, TAILLE_MINIATURE, TAILLE_MINIATURE);
        if (cache != null) {
            iv.setImageBitmap(cache);
            return;
        }
        iv.setImageDrawable(null);
        AppExecutors.arrierePlan(() -> {
            Bitmap b = ImageUtils.charger(chemin, TAILLE_MINIATURE, TAILLE_MINIATURE);
            AppExecutors.surUi(() -> {
                if (chemin.equals(iv.getTag())) {
                    if (b != null) iv.setImageBitmap(b);
                    else iv.setImageResource(R.drawable.ic_launcher);
                }
            });
        });
    }
}
