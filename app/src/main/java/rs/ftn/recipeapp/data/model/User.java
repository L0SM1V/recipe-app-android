package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;

public class User {
    @DocumentId public String id;
    public String username;
    public String email;
    public String imageId;
    public GeoPlace region;
    public String bio;
    public String role = "USER"; // USER ili ADMIN
    public int recipeCount;
}