package rs.ftn.recipeapp.data.model;

import java.util.ArrayList;
import java.util.List;

/** Podaci o skeniranom proizvodu. Sva polja osim barcode mogu biti prazna. */
public class Product {
    public String barcode;
    public String name;
    public String brand;
    public Double quantity;
    public String unit;
    public List<String> allergenIds = new ArrayList<>();
}
