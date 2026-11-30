package com.example.objetsperdus.utils;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Détecte si deux titres d'objets se ressemblent (au moins un mot significatif en commun).
 * Exemple : « Clés de voiture » et « trousseau de clés » → correspondance (« cles »).
 */
public final class CorrespondanceUtils {

    private static final Set<String> MOTS_VIDES = new HashSet<>(Arrays.asList(
            "le", "la", "les", "un", "une", "des", "de", "du", "d", "l", "et", "ou",
            "a", "au", "aux", "en", "mon", "ma", "mes", "avec", "sans", "pour", "sur", "dans"));

    private CorrespondanceUtils() { }

    public static boolean titresSimilaires(String t1, String t2) {
        Set<String> m1 = motsSignificatifs(t1);
        Set<String> m2 = motsSignificatifs(t2);
        m1.retainAll(m2);
        return !m1.isEmpty();
    }

    static Set<String> motsSignificatifs(String texte) {
        Set<String> mots = new HashSet<>();
        if (texte == null) return mots;
        // minuscules + suppression des accents
        String t = Normalizer.normalize(texte.toLowerCase(Locale.FRANCE), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        for (String mot : t.split("[^a-z0-9]+")) {
            if (mot.length() < 3 || MOTS_VIDES.contains(mot)) continue;
            // pluriel simple : « cles » et « cle » sont identiques
            if (mot.endsWith("s") || mot.endsWith("x")) mot = mot.substring(0, mot.length() - 1);
            mots.add(mot);
        }
        return mots;
    }
}
