package com.example.objetsperdus.network;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Consommation d'une API REST : géocodage inverse OpenStreetMap Nominatim.
 * Convertit des coordonnées GPS en adresse lisible.
 *
 * GET https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=..&lon=..
 * Réponse JSON : { "display_name": "...", "address": { "road": ..., "city": ... } }
 *
 * ATTENTION : méthode bloquante → à appeler dans un thread secondaire.
 */
public final class NominatimClient {

    private static final String URL_BASE = "https://nominatim.openstreetmap.org/reverse";
    private static final int TIMEOUT_MS = 10_000;

    /** Erreur réseau ou de format présentée à l'utilisateur. */
    public static class ApiException extends Exception {
        public ApiException(String message) { super(message); }
    }

    private NominatimClient() { }

    public static String adresseDepuisCoordonnees(double lat, double lon) throws ApiException {
        HttpURLConnection conn = null;
        try {
            String url = String.format(Locale.US,
                    "%s?format=jsonv2&lat=%.6f&lon=%.6f&zoom=18&addressdetails=1&accept-language=fr",
                    URL_BASE, lat, lon);
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            // Nominatim exige un User-Agent identifiant l'application
            conn.setRequestProperty("User-Agent", "ObjetsPerdusApp/1.0 (projet etudiant Android)");
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new ApiException("Erreur du serveur (code " + code + ")");
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String ligne;
                while ((ligne = br.readLine()) != null) sb.append(ligne);
            }
            return extraireAdresse(sb.toString());

        } catch (UnknownHostException e) {
            throw new ApiException("Pas de connexion Internet");
        } catch (SocketTimeoutException e) {
            throw new ApiException("Le serveur ne répond pas (délai dépassé)");
        } catch (IOException e) {
            throw new ApiException("Erreur réseau : " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Traitement du JSON : construit une adresse courte, sinon display_name. */
    static String extraireAdresse(String json) throws ApiException {
        try {
            JSONObject racine = new JSONObject(json);
            if (racine.has("error")) {
                throw new ApiException("Aucune adresse à cet endroit");
            }
            JSONObject a = racine.optJSONObject("address");
            if (a != null) {
                StringBuilder sb = new StringBuilder();
                ajouter(sb, a.optString("amenity", a.optString("building", "")));
                String rue = a.optString("road", "");
                String numero = a.optString("house_number", "");
                ajouter(sb, (numero + " " + rue).trim());
                ajouter(sb, a.optString("suburb", ""));
                ajouter(sb, a.optString("city", a.optString("town", a.optString("village", ""))));
                if (sb.length() > 0) return sb.toString();
            }
            String nom = racine.optString("display_name", "");
            if (nom.isEmpty()) throw new ApiException("Adresse introuvable");
            return nom;
        } catch (JSONException e) {
            throw new ApiException("Réponse du serveur invalide");
        }
    }

    private static void ajouter(StringBuilder sb, String morceau) {
        if (morceau == null || morceau.isEmpty()) return;
        if (sb.length() > 0) sb.append(", ");
        sb.append(morceau);
    }
}
