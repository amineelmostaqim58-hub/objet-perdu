package com.example.objetsperdus.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Règles de validation des saisies (Java pur : testées par ValidationUtilsTest).
 * Chaque méthode renvoie null si la valeur est valide, sinon le message d'erreur.
 */
public final class ValidationUtils {

    public static final String FORMAT_DATE = "dd/MM/yyyy";

    private ValidationUtils() { }

    public static String validerTitre(String titre) {
        if (titre == null || titre.trim().isEmpty()) return "Le nom de l'objet est obligatoire";
        int n = titre.trim().length();
        if (n < 3) return "Au moins 3 caractères";
        if (n > 60) return "60 caractères maximum";
        return null;
    }

    public static String validerLieu(String lieu) {
        if (lieu == null || lieu.trim().isEmpty()) return "Le lieu est obligatoire";
        if (lieu.trim().length() < 3) return "Lieu trop court";
        return null;
    }

    /** Téléphone : 8 à 15 chiffres, espaces / tirets / points autorisés, « + » initial facultatif. */
    public static String validerTelephone(String tel) {
        if (tel == null || tel.trim().isEmpty()) return "Le téléphone est obligatoire";
        String t = tel.trim().replaceAll("[\\s.\\-]", "");
        if (!t.matches("\\+?[0-9]{8,15}")) return "Numéro de téléphone invalide";
        return null;
    }

    /** Date au format jj/mm/aaaa, qui ne doit pas être dans le futur. */
    public static String validerDate(String date, Date aujourdhui) {
        if (date == null || date.trim().isEmpty()) return "Choisissez une date";
        SimpleDateFormat sdf = new SimpleDateFormat(FORMAT_DATE, Locale.FRANCE);
        sdf.setLenient(false);
        try {
            Date d = sdf.parse(date.trim());
            if (d == null) return "Date invalide";
            if (d.after(aujourdhui)) return "La date ne peut pas être dans le futur";
        } catch (ParseException e) {
            return "Date invalide";
        }
        return null;
    }
}
