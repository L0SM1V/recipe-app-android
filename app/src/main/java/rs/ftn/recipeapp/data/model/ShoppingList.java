package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ShoppingList {
    @DocumentId public String id;
    public String name;
    public Date createdAt;
    public Date shoppingAt;
    public boolean permanent; // ne arhivira se sama poslije kupovine
    public boolean archived;
    public Date archivedAt;
    public List<ShoppingItem> items = new ArrayList<>();
}
