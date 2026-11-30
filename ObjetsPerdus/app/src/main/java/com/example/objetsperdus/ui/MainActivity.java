package com.example.objetsperdus.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.objetsperdus.R;
import com.example.objetsperdus.data.ObjetDao;
import com.example.objetsperdus.data.ObjetPerdu;
import com.example.objetsperdus.receiver.NetworkReceiver;
import com.example.objetsperdus.utils.AppExecutors;
import com.example.objetsperdus.utils.ImageUtils;
import com.example.objetsperdus.utils.NotificationHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Écran principal : liste des objets (ListView + adaptateur personnalisé),
 * recherche, filtre, menu d'options et menu contextuel.
 */
public class MainActivity extends AppCompatActivity {

    private EditText etRecherche;
    private Spinner spFiltre;
    private ListView lvObjets;
    private ProgressBar progressBar;
    private TextView tvVide, tvHorsLigne;

    private ObjetDao dao;
    private ObjetAdapter adapter;
    private final List<ObjetPerdu> objets = new ArrayList<>();

    private NetworkReceiver networkReceiver;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable rechercheDifferee = this::chargerObjets;
    private int numeroRequete = 0; // ignore les résultats d'une ancienne recherche

    private final ActivityResultLauncher<String> demandeNotif =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), accorde -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dao = new ObjetDao(this);
        NotificationHelper.creerCanal(this);
        demanderPermissionNotifications();

        etRecherche = findViewById(R.id.etRecherche);
        spFiltre = findViewById(R.id.spFiltre);
        lvObjets = findViewById(R.id.lvObjets);
        progressBar = findViewById(R.id.progressBar);
        tvVide = findViewById(R.id.tvVide);
        tvHorsLigne = findViewById(R.id.tvHorsLigne);
        Button btnDeclarer = findViewById(R.id.btnDeclarer);

        // ListView + adaptateur personnalisé
        adapter = new ObjetAdapter(this, objets);
        lvObjets.setAdapter(adapter);
        lvObjets.setOnItemClickListener((parent, view, position, id) ->
                ouvrirDetail(objets.get(position).getId()));
        registerForContextMenu(lvObjets); // appui long → menu contextuel

        // Spinner de filtre (ArrayAdapter à partir d'un tableau de ressources)
        ArrayAdapter<CharSequence> filtreAdapter = ArrayAdapter.createFromResource(this,
                R.array.filtres, android.R.layout.simple_spinner_item);
        filtreAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spFiltre.setAdapter(filtreAdapter);
        spFiltre.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                chargerObjets();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Recherche en direct (petit délai pour ne pas interroger la base à chaque lettre)
        etRecherche.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(rechercheDifferee);
                handler.postDelayed(rechercheDifferee, 300);
            }
        });

        btnDeclarer.setOnClickListener(v -> ouvrirFormulaire(-1));

        networkReceiver = new NetworkReceiver(connecte ->
                tvHorsLigne.setVisibility(connecte ? View.GONE : View.VISIBLE));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // BroadcastReceiver enregistré dynamiquement pendant que l'écran est visible
        ContextCompat.registerReceiver(this, networkReceiver, NetworkReceiver.filtre(),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        tvHorsLigne.setVisibility(NetworkReceiver.estConnecte(this) ? View.GONE : View.VISIBLE);
        chargerObjets(); // rafraîchit la liste au retour du formulaire ou du détail
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(networkReceiver);
        handler.removeCallbacks(rechercheDifferee);
    }

    // ---------------- Chargement (thread secondaire + ProgressBar) ----------------
    private void chargerObjets() {
        final int requete = ++numeroRequete;
        final String motCle = etRecherche.getText().toString();
        final String type;
        switch (spFiltre.getSelectedItemPosition()) {
            case 1: type = ObjetPerdu.TYPE_PERDU; break;
            case 2: type = ObjetPerdu.TYPE_TROUVE; break;
            default: type = null;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvVide.setVisibility(View.GONE);

        AppExecutors.arrierePlan(() -> {
            List<ObjetPerdu> resultat;
            try {
                resultat = dao.rechercher(motCle, type);
            } catch (Exception e) {
                resultat = null;
            }
            final List<ObjetPerdu> liste = resultat;
            AppExecutors.surUi(() -> {
                if (isFinishing() || requete != numeroRequete) return;
                progressBar.setVisibility(View.GONE);
                if (liste == null) {
                    Toast.makeText(this, R.string.erreur_base, Toast.LENGTH_LONG).show();
                    return;
                }
                objets.clear();
                objets.addAll(liste);
                adapter.notifyDataSetChanged();
                tvVide.setVisibility(objets.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    // ---------------- Navigation (Intents explicites) ----------------
    private void ouvrirDetail(long id) {
        Intent intent = new Intent(this, DetailObjetActivity.class);
        intent.putExtra(DetailObjetActivity.EXTRA_OBJET_ID, id);
        startActivity(intent);
    }

    /** id = -1 : ajout, sinon modification de l'objet. */
    private void ouvrirFormulaire(long id) {
        Intent intent = new Intent(this, AjoutObjetActivity.class);
        if (id > 0) intent.putExtra(AjoutObjetActivity.EXTRA_OBJET_ID, id);
        startActivity(intent);
    }

    // ---------------- Menu d'options ----------------
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_declarer) {
            ouvrirFormulaire(-1);
            return true;
        } else if (id == R.id.action_actualiser) {
            chargerObjets();
            return true;
        } else if (id == R.id.action_a_propos) {
            startActivity(new Intent(this, AProposActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------- Menu contextuel (appui long) ----------------
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        menu.setHeaderTitle(objets.get(info.position).getTitre());
        getMenuInflater().inflate(R.menu.menu_contextuel, menu);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        if (info == null || info.position >= objets.size()) return super.onContextItemSelected(item);
        ObjetPerdu o = objets.get(info.position);
        if (item.getItemId() == R.id.ctx_modifier) {
            ouvrirFormulaire(o.getId());
            return true;
        } else if (item.getItemId() == R.id.ctx_supprimer) {
            confirmerSuppression(o);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    // ---------------- Boîte de dialogue de confirmation ----------------
    private void confirmerSuppression(ObjetPerdu o) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirmer_suppression)
                .setMessage(getString(R.string.message_suppression, o.getTitre()))
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton(R.string.supprimer, (d, w) -> supprimer(o))
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    private void supprimer(ObjetPerdu o) {
        progressBar.setVisibility(View.VISIBLE);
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
                chargerObjets();
            });
        });
    }

    // ---------------- Permission notifications (Android 13+) ----------------
    private void demanderPermissionNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            demandeNotif.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
