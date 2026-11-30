package com.example.objetsperdus.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetDao;
import com.example.objetsperdus.data.ObjetPerdu;
import com.example.objetsperdus.network.NominatimClient;
import com.example.objetsperdus.receiver.NetworkReceiver;
import com.example.objetsperdus.utils.AppExecutors;
import com.example.objetsperdus.utils.CorrespondanceUtils;
import com.example.objetsperdus.utils.ImageUtils;
import com.example.objetsperdus.utils.NotificationHelper;
import com.example.objetsperdus.utils.ValidationUtils;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formulaire de déclaration (ajout) et de modification d'un objet.
 * Photo (caméra / galerie), date (DatePickerDialog), position GPS + adresse (API REST),
 * validation des saisies, enregistrement SQLite en arrière-plan, notifications.
 */
public class AjoutObjetActivity extends AppCompatActivity {

    public static final String EXTRA_OBJET_ID = "com.example.objetsperdus.EXTRA_OBJET_ID";

    private static final String ETAT_DATE = "date";
    private static final String ETAT_PHOTO = "photo";
    private static final String ETAT_PHOTO_CAMERA = "photo_camera";
    private static final String ETAT_LAT = "lat";
    private static final String ETAT_LON = "lon";
    private static final long DELAI_GPS_MS = 20_000;

    private RadioButton rbPerdu, rbTrouve;
    private EditText etTitre, etDescription, etLieu, etContact;
    private Spinner spCategorie;
    private Button btnDate, btnPosition, btnEnregistrer;
    private ImageView ivPhoto;
    private CheckBox cbRestitue;
    private LinearLayout layoutChargement;
    private TextView tvChargement;
    private ProgressBar progressEnregistrement;

    private ObjetDao dao;
    private long objetId = -1;              // -1 = ajout
    private ObjetPerdu objetExistant;       // en modification

    private String dateChoisie;
    private String photoInitiale;           // photo enregistrée en base (modification)
    private String photoCourante;           // photo affichée actuellement
    private String photoCameraEnAttente;    // fichier en cours de prise de vue
    private Double latitude, longitude;
    private boolean enregistre = false;

    private LocationManager locationManager;
    private LocationListener locationListener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable delaiGpsDepasse = this::gpsDelaiDepasse;

    private NetworkReceiver networkReceiver;
    private boolean connecte = true;

    // ---------- Résultats d'activités (Intents implicites) ----------
    private final ActivityResultLauncher<Uri> lanceurCamera =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), this::photoPrise);

    private final ActivityResultLauncher<String> lanceurGalerie =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::imageChoisie);

    private final ActivityResultLauncher<String[]> demandeLocalisation =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), this::reponsePermissionLocalisation);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ajout_objet);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        dao = new ObjetDao(this);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        lierVues();

        ArrayAdapter<CharSequence> catAdapter = ArrayAdapter.createFromResource(this,
                R.array.categories, android.R.layout.simple_spinner_item);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategorie.setAdapter(catAdapter);

        // Données reçues par l'Intent explicite
        objetId = getIntent().getLongExtra(EXTRA_OBJET_ID, -1);
        setTitle(objetId > 0 ? R.string.titre_modif : R.string.titre_ajout);

        if (savedInstanceState != null) {
            restaurerEtat(savedInstanceState);
        } else {
            definirDate(new SimpleDateFormat(ValidationUtils.FORMAT_DATE, Locale.FRANCE).format(new Date()));
        }

        if (objetId > 0) {
            cbRestitue.setVisibility(View.VISIBLE);
            chargerObjetExistant(savedInstanceState == null);
        }

        btnDate.setOnClickListener(v -> choisirDate());
        btnPosition.setOnClickListener(v -> verifierPermissionLocalisation());
        findViewById(R.id.btnCamera).setOnClickListener(v -> prendrePhoto());
        findViewById(R.id.btnGalerie).setOnClickListener(v -> lanceurGalerie.launch("image/*"));
        btnEnregistrer.setOnClickListener(v -> enregistrer());

        networkReceiver = new NetworkReceiver(c -> connecte = c);
    }

    private void lierVues() {
        rbPerdu = findViewById(R.id.rbPerdu);
        rbTrouve = findViewById(R.id.rbTrouve);
        etTitre = findViewById(R.id.etTitre);
        etDescription = findViewById(R.id.etDescription);
        etLieu = findViewById(R.id.etLieu);
        etContact = findViewById(R.id.etContact);
        spCategorie = findViewById(R.id.spCategorie);
        btnDate = findViewById(R.id.btnDate);
        btnPosition = findViewById(R.id.btnPosition);
        btnEnregistrer = findViewById(R.id.btnEnregistrer);
        ivPhoto = findViewById(R.id.ivPhoto);
        cbRestitue = findViewById(R.id.cbRestitue);
        layoutChargement = findViewById(R.id.layoutChargement);
        tvChargement = findViewById(R.id.tvChargement);
        progressEnregistrement = findViewById(R.id.progressEnregistrement);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ContextCompat.registerReceiver(this, networkReceiver, NetworkReceiver.filtre(),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        connecte = NetworkReceiver.estConnecte(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(networkReceiver);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        arreterGps();
        // Formulaire abandonné : on supprime la nouvelle photo qui ne sera jamais utilisée
        if (isFinishing() && !enregistre && photoCourante != null && !photoCourante.equals(photoInitiale)) {
            String aSupprimer = photoCourante;
            AppExecutors.arrierePlan(() -> ImageUtils.supprimer(aSupprimer));
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------- Sauvegarde de l'état (rotation de l'écran) ----------------
    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(ETAT_DATE, dateChoisie);
        out.putString(ETAT_PHOTO, photoCourante);
        out.putString(ETAT_PHOTO_CAMERA, photoCameraEnAttente);
        if (latitude != null && longitude != null) {
            out.putDouble(ETAT_LAT, latitude);
            out.putDouble(ETAT_LON, longitude);
        }
    }

    private void restaurerEtat(Bundle b) {
        definirDate(b.getString(ETAT_DATE));
        photoCourante = b.getString(ETAT_PHOTO);
        photoCameraEnAttente = b.getString(ETAT_PHOTO_CAMERA);
        if (b.containsKey(ETAT_LAT)) {
            latitude = b.getDouble(ETAT_LAT);
            longitude = b.getDouble(ETAT_LON);
        }
        afficherPhoto(photoCourante);
    }

    // ---------------- Mode modification : chargement en arrière-plan ----------------
    private void chargerObjetExistant(boolean remplirChamps) {
        progressEnregistrement.setVisibility(View.VISIBLE);
        btnEnregistrer.setEnabled(false);
        AppExecutors.arrierePlan(() -> {
            ObjetPerdu o = dao.getParId(objetId);
            AppExecutors.surUi(() -> {
                if (isFinishing()) return;
                progressEnregistrement.setVisibility(View.GONE);
                btnEnregistrer.setEnabled(true);
                if (o == null) {
                    Toast.makeText(this, R.string.objet_introuvable, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                objetExistant = o;
                photoInitiale = o.getPhotoPath();
                if (remplirChamps) remplirFormulaire(o);
            });
        });
    }

    private void remplirFormulaire(ObjetPerdu o) {
        rbPerdu.setChecked(o.isPerdu());
        rbTrouve.setChecked(!o.isPerdu());
        etTitre.setText(o.getTitre());
        etDescription.setText(o.getDescription());
        etLieu.setText(o.getLieu());
        etContact.setText(o.getContact());
        cbRestitue.setChecked(o.isRestitue());
        String[] cats = getResources().getStringArray(R.array.categories);
        int pos = Arrays.asList(cats).indexOf(o.getCategorie());
        spCategorie.setSelection(Math.max(pos, 0));
        definirDate(o.getDateObjet());
        latitude = o.getLatitude();
        longitude = o.getLongitude();
        photoCourante = o.getPhotoPath();
        afficherPhoto(photoCourante);
    }

    // ---------------- Date (DatePickerDialog) ----------------
    private void definirDate(String date) {
        dateChoisie = date;
        btnDate.setText(date != null ? date : getString(R.string.choisir_date));
    }

    private void choisirDate() {
        Calendar cal = Calendar.getInstance();
        try {
            if (dateChoisie != null) {
                Date d = new SimpleDateFormat(ValidationUtils.FORMAT_DATE, Locale.FRANCE).parse(dateChoisie);
                if (d != null) cal.setTime(d);
            }
        } catch (Exception ignored) { }

        DatePickerDialog dlg = new DatePickerDialog(this, (view, annee, mois, jour) ->
                definirDate(String.format(Locale.FRANCE, "%02d/%02d/%04d", jour, mois + 1, annee)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.getDatePicker().setMaxDate(System.currentTimeMillis()); // pas de date future
        dlg.show();
    }

    // ---------------- Photo : caméra (Intent implicite ACTION_IMAGE_CAPTURE) ----------------
    private void prendrePhoto() {
        try {
            File fichier = ImageUtils.creerFichierPhoto(this);
            photoCameraEnAttente = fichier.getAbsolutePath();
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", fichier);
            lanceurCamera.launch(uri);
        } catch (IOException e) {
            Toast.makeText(this, R.string.erreur_photo, Toast.LENGTH_SHORT).show();
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.pas_de_camera, Toast.LENGTH_SHORT).show();
        }
    }

    private void photoPrise(Boolean succes) {
        if (photoCameraEnAttente == null) return;
        if (Boolean.TRUE.equals(succes)) {
            remplacerPhoto(photoCameraEnAttente);
        } else {
            ImageUtils.supprimer(photoCameraEnAttente); // prise de vue annulée
        }
        photoCameraEnAttente = null;
    }

    // ---------------- Photo : galerie (Intent implicite GET_CONTENT) ----------------
    private void imageChoisie(Uri uri) {
        if (uri == null) return;
        afficherChargement(true, getString(R.string.photo) + "…");
        AppExecutors.arrierePlan(() -> {   // copie du fichier = traitement long
            String chemin = null;
            try {
                chemin = ImageUtils.copierDepuisUri(this, uri).getAbsolutePath();
            } catch (IOException | SecurityException e) {
                // chemin reste null
            }
            final String resultat = chemin;
            AppExecutors.surUi(() -> {
                afficherChargement(false, null);
                if (resultat == null) {
                    Toast.makeText(this, R.string.erreur_photo, Toast.LENGTH_SHORT).show();
                } else {
                    remplacerPhoto(resultat);
                }
            });
        });
    }

    /** Remplace la photo courante ; supprime l'ancienne si elle n'était pas encore enregistrée. */
    private void remplacerPhoto(String nouveauChemin) {
        if (photoCourante != null && !photoCourante.equals(photoInitiale)) {
            ImageUtils.supprimer(photoCourante);
        }
        photoCourante = nouveauChemin;
        afficherPhoto(photoCourante);
    }

    private void afficherPhoto(String chemin) {
        if (chemin == null) {
            ivPhoto.setImageDrawable(null);
            return;
        }
        AppExecutors.arrierePlan(() -> {
            Bitmap b = ImageUtils.charger(chemin, 800, 600);
            AppExecutors.surUi(() -> {
                if (chemin.equals(photoCourante)) ivPhoto.setImageBitmap(b);
            });
        });
    }

    // ---------------- Géolocalisation (API native) ----------------
    private void verifierPermissionLocalisation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            obtenirPosition();
        } else {
            demandeLocalisation.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void reponsePermissionLocalisation(Map<String, Boolean> resultat) {
        if (resultat.containsValue(true)) {
            obtenirPosition();
        } else {
            Toast.makeText(this, R.string.localisation_refusee, Toast.LENGTH_LONG).show();
        }
    }

    @SuppressLint("MissingPermission") // permission vérifiée avant l'appel
    private void obtenirPosition() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean gps = fine && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean reseau = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        if (!gps && !reseau) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.localisation_desactivee)
                    .setPositiveButton("Paramètres", (d, w) ->
                            ouvrirIntentImplicite(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                    .setNegativeButton(R.string.annuler, null)
                    .show();
            return;
        }

        try {
            // 1) Dernière position connue si elle est récente (moins de 2 minutes)
            Location derniere = plusRecente(
                    gps ? locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) : null,
                    reseau ? locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) : null);
            if (derniere != null && System.currentTimeMillis() - derniere.getTime() < 120_000) {
                positionObtenue(derniere);
                return;
            }

            // 2) Sinon on demande une nouvelle position
            afficherChargement(true, getString(R.string.recherche_position));
            btnPosition.setEnabled(false);
            arreterGps();
            locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    arreterGps();
                    positionObtenue(location);
                }

                // Méthodes à implémenter pour les anciennes versions d'Android
                @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
                @Override public void onProviderEnabled(@NonNull String provider) { }
                @Override public void onProviderDisabled(@NonNull String provider) { }
            };
            String fournisseur = gps ? LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
            locationManager.requestLocationUpdates(fournisseur, 0, 0, locationListener, Looper.getMainLooper());
            handler.postDelayed(delaiGpsDepasse, DELAI_GPS_MS);
        } catch (SecurityException e) {
            afficherChargement(false, null);
            btnPosition.setEnabled(true);
            Toast.makeText(this, R.string.localisation_refusee, Toast.LENGTH_LONG).show();
        }
    }

    @SuppressLint("MissingPermission")
    private void gpsDelaiDepasse() {
        arreterGps();
        Location derniere = null;
        try {
            derniere = plusRecente(locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER),
                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER));
        } catch (SecurityException ignored) { }
        if (derniere != null) {
            positionObtenue(derniere);
        } else {
            afficherChargement(false, null);
            Toast.makeText(this, R.string.localisation_echec, Toast.LENGTH_LONG).show();
        }
    }

    private void arreterGps() {
        handler.removeCallbacks(delaiGpsDepasse);
        if (locationListener != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }
        btnPosition.setEnabled(true);
    }

    private static Location plusRecente(Location a, Location b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.getTime() >= b.getTime() ? a : b;
    }

    /** Position GPS reçue → appel de l'API REST dans un thread secondaire. */
    private void positionObtenue(Location location) {
        latitude = location.getLatitude();
        longitude = location.getLongitude();
        final String coords = String.format(Locale.US, "%.5f, %.5f", latitude, longitude);

        if (!connecte) {
            afficherChargement(false, null);
            if (etLieu.getText().toString().trim().isEmpty()) etLieu.setText(coords);
            Toast.makeText(this, R.string.pas_de_reseau, Toast.LENGTH_LONG).show();
            return;
        }

        afficherChargement(true, getString(R.string.recherche_adresse));
        btnPosition.setEnabled(false);
        final double lat = latitude, lon = longitude;
        AppExecutors.arrierePlan(() -> {
            String adresse = null;
            String erreur = null;
            try {
                adresse = NominatimClient.adresseDepuisCoordonnees(lat, lon);
            } catch (NominatimClient.ApiException e) {
                erreur = e.getMessage();
            }
            final String a = adresse, err = erreur;
            AppExecutors.surUi(() -> {
                if (isFinishing()) return;
                afficherChargement(false, null);
                btnPosition.setEnabled(true);
                if (a != null) {
                    etLieu.setText(a);
                    etLieu.setError(null);
                } else {
                    if (etLieu.getText().toString().trim().isEmpty()) etLieu.setText(coords);
                    Toast.makeText(this, err, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void afficherChargement(boolean visible, String message) {
        layoutChargement.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (message != null) tvChargement.setText(message);
    }

    private void ouvrirIntentImplicite(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.pas_appli, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- Validation + enregistrement ----------------
    private boolean valider() {
        boolean ok = true;
        String err;

        if ((err = ValidationUtils.validerTitre(etTitre.getText().toString())) != null) {
            etTitre.setError(err);
            ok = false;
        }
        if ((err = ValidationUtils.validerLieu(etLieu.getText().toString())) != null) {
            etLieu.setError(err);
            ok = false;
        }
        if ((err = ValidationUtils.validerTelephone(etContact.getText().toString())) != null) {
            etContact.setError(err);
            ok = false;
        }
        if ((err = ValidationUtils.validerDate(dateChoisie, new Date())) != null) {
            btnDate.setError(err);
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show();
            ok = false;
        }
        return ok;
    }

    private void enregistrer() {
        if (!valider()) return;

        final ObjetPerdu o = objetExistant != null ? objetExistant : new ObjetPerdu();
        o.setType(rbPerdu.isChecked() ? ObjetPerdu.TYPE_PERDU : ObjetPerdu.TYPE_TROUVE);
        o.setTitre(etTitre.getText().toString().trim());
        o.setDescription(etDescription.getText().toString().trim());
        o.setCategorie(spCategorie.getSelectedItem().toString());
        o.setDateObjet(dateChoisie);
        o.setLieu(etLieu.getText().toString().trim());
        o.setContact(etContact.getText().toString().trim());
        o.setLatitude(latitude);
        o.setLongitude(longitude);
        o.setPhotoPath(photoCourante);
        o.setRestitue(cbRestitue.isChecked());

        final boolean ajout = objetExistant == null;
        final String anciennePhoto = photoInitiale;

        btnEnregistrer.setEnabled(false);
        progressEnregistrement.setVisibility(View.VISIBLE);

        AppExecutors.arrierePlan(() -> {
            boolean succes;
            try {
                if (ajout) {
                    succes = dao.inserer(o) > 0;
                } else {
                    succes = dao.modifier(o) > 0;
                    // photo remplacée : l'ancienne n'est plus utile
                    if (succes && anciennePhoto != null && !anciennePhoto.equals(o.getPhotoPath())) {
                        ImageUtils.supprimer(anciennePhoto);
                    }
                }
            } catch (Exception e) {
                succes = false;
            }
            // Notifications : une erreur ici ne doit pas annuler l'enregistrement
            if (succes && !o.isRestitue()) {
                try {
                    if (ajout) NotificationHelper.notifierDeclaration(this, o);
                    chercherCorrespondances(o);
                } catch (Exception ignored) { }
            }
            final boolean resultat = succes;
            AppExecutors.surUi(() -> {
                progressEnregistrement.setVisibility(View.GONE);
                btnEnregistrer.setEnabled(true);
                if (resultat) {
                    enregistre = true;
                    Toast.makeText(this, R.string.enregistre, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, R.string.erreur_base, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    /** Exécuté dans le thread secondaire : notifie les objets qui ressemblent à la déclaration. */
    private void chercherCorrespondances(ObjetPerdu o) {
        List<ObjetPerdu> candidats = dao.candidatsCorrespondance(o);
        int notifies = 0;
        for (ObjetPerdu c : candidats) {
            if (CorrespondanceUtils.titresSimilaires(o.getTitre(), c.getTitre())) {
                NotificationHelper.notifierCorrespondance(this, o, c);
                if (++notifies >= 3) break; // pas plus de 3 notifications à la fois
            }
        }
    }
}
