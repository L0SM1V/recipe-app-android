package rs.ftn.recipeapp.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;

@Entity(tableName = "pantry", primaryKeys = {"userId", "id"})
public class PantryItem {
    @NonNull public String userId = "";
    @NonNull public String id = "";
    public String ingredientId;
    public String name;
    public boolean branded;
    public String brand;
    public Double quantity;
    public String unit;
    public Long expiryDate;
    public String barcode;
    public Double packageQuantity; // jedno pakovanje, za ponovno skeniranje
    public boolean expiryNotified;

    // samo lokalno, za sinhronizaciju
    public boolean synced;
    public boolean deleted;
    public long updatedAt;
}
