package com.example.objetsperdus.data;

/**
 * Modèle : une déclaration d'objet perdu ou trouvé.
 */
public class ObjetPerdu {

    public static final String TYPE_PERDU = "PERDU";
    public static final String TYPE_TROUVE = "TROUVE";

    private long id;
    private String type = TYPE_PERDU;
    private String titre;
    private String description;
    private String categorie;
    private String dateObjet;      // format jj/mm/aaaa
    private String lieu;
    private Double latitude;       // null si non localisé
    private Double longitude;
    private String contact;
    private String photoPath;      // chemin absolu du fichier, null si pas de photo
    private boolean restitue;
    private long dateCreation;

    public boolean isPerdu() {
        return TYPE_PERDU.equals(type);
    }

    public boolean aDesCoordonnees() {
        return latitude != null && longitude != null;
    }

    // ----- Getters / setters -----
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getDateObjet() { return dateObjet; }
    public void setDateObjet(String dateObjet) { this.dateObjet = dateObjet; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public boolean isRestitue() { return restitue; }
    public void setRestitue(boolean restitue) { this.restitue = restitue; }

    public long getDateCreation() { return dateCreation; }
    public void setDateCreation(long dateCreation) { this.dateCreation = dateCreation; }
}
