package com.example.objetsperdus;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.objetsperdus.utils.CorrespondanceUtils;
import com.example.objetsperdus.utils.ValidationUtils;

import org.junit.Test;

import java.util.Calendar;
import java.util.Date;

/** Tests unitaires (JUnit) des règles de validation et de correspondance. Lancer : clic droit → Run. */
public class ValidationUtilsTest {

    private Date date(int annee, int mois, int jour) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(annee, mois - 1, jour);
        return c.getTime();
    }

    @Test
    public void titre() {
        assertNotNull(ValidationUtils.validerTitre(""));
        assertNotNull(ValidationUtils.validerTitre("  "));
        assertNotNull(ValidationUtils.validerTitre("ab"));
        assertNull(ValidationUtils.validerTitre("Clés"));
    }

    @Test
    public void lieu() {
        assertNotNull(ValidationUtils.validerLieu(null));
        assertNull(ValidationUtils.validerLieu("Bibliothèque"));
    }

    @Test
    public void telephone() {
        assertNull(ValidationUtils.validerTelephone("0612345678"));
        assertNull(ValidationUtils.validerTelephone("+212 6 12 34 56 78"));
        assertNull(ValidationUtils.validerTelephone("06.12.34.56.78"));
        assertNotNull(ValidationUtils.validerTelephone("12345"));
        assertNotNull(ValidationUtils.validerTelephone("06abc45678"));
        assertNotNull(ValidationUtils.validerTelephone(""));
    }

    @Test
    public void dateObjet() {
        Date aujourdhui = date(2026, 11, 30);
        assertNull(ValidationUtils.validerDate("29/11/2026", aujourdhui));
        assertNull(ValidationUtils.validerDate("30/11/2026", aujourdhui));
        assertNotNull(ValidationUtils.validerDate("01/12/2026", aujourdhui)); // futur
        assertNotNull(ValidationUtils.validerDate("31/02/2026", aujourdhui)); // n'existe pas
        assertNotNull(ValidationUtils.validerDate("abc", aujourdhui));
        assertNotNull(ValidationUtils.validerDate(null, aujourdhui));
    }

    @Test
    public void correspondance() {
        assertTrue(CorrespondanceUtils.titresSimilaires("Clés de voiture", "Trousseau de clés"));
        assertTrue(CorrespondanceUtils.titresSimilaires("iPhone noir", "IPHONE 13"));
        assertFalse(CorrespondanceUtils.titresSimilaires("Portefeuille marron", "Sac à dos"));
        assertFalse(CorrespondanceUtils.titresSimilaires("La clé", "Le sac"));
    }
}
