package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;

public class ReferenceItem {
    @DocumentId public String id;
    public String name;
}