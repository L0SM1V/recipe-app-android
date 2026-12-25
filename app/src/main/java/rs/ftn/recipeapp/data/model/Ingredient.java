package rs.ftn.recipeapp.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.ArrayList;
import java.util.List;

public class Ingredient {
    @DocumentId public String id;
    public String name;
    public String categoryId;
    public String unit;
    public boolean quantityOptional;
    public boolean branded;
    public String brand;
    public String barcode;
    public List<String> allergenIds = new ArrayList<>();
}