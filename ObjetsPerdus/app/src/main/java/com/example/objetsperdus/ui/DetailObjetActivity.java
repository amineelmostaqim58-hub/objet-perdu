package com.example.objetsperdus.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetDao;
import com.example.objetsperdus.data.ObjetPerdu;
import com.example.objetsperdus.utils.AppExecutors;
import com.example.objetsperdus.utils.ImageUtils;

import java.util.Locale;

/**
 * Détail d'un objet. Reçoit l'identifiant par l'Intent (EXTRA_OBJET_ID).
 * Intents implicites : appeler (ACTION_DIAL), carte (ACTION_VIEW geo:), partager (ACTION_SEND).
 */
public class DetailObjetActivity extends AppCompatActivity {

    public static final String EXTRA_OBJET_ID = "com.example.objetsperdus.EXTRA_OBJET_ID";

    private ImageView ivPhoto;
    private TextView tvAucunePhoto, tvBadge, tvTitre, tvCategorie, tvDescription, tvDate, tvLieu, tvContact;

    private ObjetDao dao;
    private long objetId;
    private ObjetPerdu objet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_objet);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        dao = new ObjetDao(this);
        objetId = getIntent().getLongExtra(EXTRA_OBJET_ID, -1);

        ivPhoto = findViewById(R.id.ivPhoto);
        tvAucunePhoto = findViewById(R.id.tvAucunePhoto);
        tvBadge = findViewById(R.id.tvBadge);
        tvTitre = findViewById(R.id.tvTitre);
        tvCategorie = findViewById(R.id.tvCategorie);
        tvDescription = findViewById(R.id.tvDescription);
        tvDate = findViewById(R.id.tvDate);
        tvLieu = findViewById(R.id.tvLieu);
        tvContact = findViewById(R.id.tvContact);
        Button btnAppeler = findViewById(R.id.btnAppeler);
        Button btnCarte = findViewById(R.id.btnCarte);

        btnAppeler.setOnClickListener(v -> appeler());
        btnCarte.setOnClickListener(v -> ouvrirCarte());
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger(); // rechargé au retour de la modification
    }

    private void charger() {
        AppExecutors.arrierePlan(() -> {
            ObjetPerdu o = dao.getParId(objetId);
            Bitmap photo = o != null ? ImageUtils.charger(o.getPhotoPath(), 1000, 700) : null;
            AppExecutors.surUi(() -> {
                if (isFinishing()) return;
                if (o == null) {
                    Toast.makeText(this, R.string.objet_introuvable, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                objet = o;
                afficher(o, photo);
            });
        });
    }

    private void afficher(ObjetPerdu o, Bitmap photo) {
        setTitle(o.isPerdu() ? R.string.badge_perdu : R.string.badge_trouve);
        BadgeUtils.appliquer(tvBadge, o);
        tvTitre.setText(o.getTitre());
        tvCategorie.setText(o.getCategorie());
        tvDescription.setText(TextUtils.isEmpty(o.getDescription()) ? "—" : o.getDescription());
        tvDate.setText(o.getDateObjet());
        tvLieu.setText(o.getLieu());
        tvContact.setText(o.getContact());

        if (photo != null) {
            ivPhoto.setImageBitmap(photo);
            tvAucunePhoto.setVisibility(View.GONE);
        } else {
            ivPhoto.setImageDrawable(null);
            tvAucunePhoto.setVisibility(View.VISIBLE);
        }
    }

    // ---------------- Intents implicites ----------------
    private void appeler() {
        if (objet == null) return;
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + objet.getContact()));
        lancer(intent);
    }

    private void ouvrirCarte() {
        if (objet == null) return;
        Uri uri;
        if (objet.aDesCoordonnees()) {
            uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)",
                    objet.getLatitude(), objet.getLongitude(),
                    objet.getLatitude(), objet.getLongitude(), Uri.encode(objet.getTitre())));
        } else {
            uri = Uri.parse("geo:0,0?q=" + Uri.encode(objet.getLieu()));
        }
        lancer(new Intent(Intent.ACTION_VIEW, uri));
    }

    private void partager() {
        if (objet == null) return;
        String texte = (objet.isPerdu() ? "🔎 Objet PERDU : " : "✅ Objet TROUVÉ : ") + objet.getTitre()
                + "\nCatégorie : " + objet.getCategorie()
                + "\nDate : " + objet.getDateObjet()
                + "\nLieu : " + objet.getLieu()
                + (TextUtils.isEmpty(objet.getDescription()) ? "" : "\n" + objet.getDescription())
                + "\nContact : " + objet.getContact();
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, objet.getTitre());
        intent.putExtra(Intent.EXTRA_TEXT, texte);
        lancer(Intent.createChooser(intent, getString(R.string.partager)));
    }

    private void lancer(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.pas_appli, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- Menu ----------------
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_partager) {
            partager();
            return true;
        } else if (id == R.id.action_modifier) {
            Intent intent = new Intent(this, AjoutObjetActivity.class);
            intent.putExtra(AjoutObjetActivity.EXTRA_OBJET_ID, objetId);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_supprimer) {
            confirmerSuppression();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------- Suppression avec confirmation ----------------
    private void confirmerSuppression() {
        if (objet == null) return;
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirmer_suppression)
                .setMessage(getString(R.string.message_suppression, objet.getTitre()))
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton(R.string.supprimer, (d, w) -> supprimer())
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    private void supprimer() {
        final ObjetPerdu o = objet;
        AppExecutors.arrierePlan(() -> {
            boolean ok;
            try {
                ok = dao.supprimer(o.getId()) > 0;
                if (ok) ImageUtils.supprimer(o.getPhotoPath());
            } catch (Exception e) {
                ok = false;
            }
            final boolean succes = ok;
            AppExecutors.surUi(() -> {
                Toast.makeText(this, succes ? R.string.supprime : R.string.erreur_base, Toast.LENGTH_SHORT).show();
                if (succes) finish(); // retour à la liste, rechargée dans onResume
            });
        });
    }
}
