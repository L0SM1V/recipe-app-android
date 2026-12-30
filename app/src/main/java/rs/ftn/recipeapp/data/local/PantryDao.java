package rs.ftn.recipeapp.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PantryDao {
    @Query("SELECT * FROM pantry WHERE userId = :userId AND deleted = 0 ORDER BY name")
    LiveData<List<PantryItem>> observe(String userId);

    @Query("SELECT * FROM pantry WHERE userId = :userId")
    List<PantryItem> getAll(String userId);

    @Query("SELECT * FROM pantry WHERE userId = :userId AND synced = 0")
    List<PantryItem> getUnsynced(String userId);

    @Query("SELECT * FROM pantry WHERE userId = :userId AND deleted = 0 AND expiryNotified = 0 "
            + "AND expiryDate IS NOT NULL AND expiryDate <= :limit")
    List<PantryItem> getExpiring(String userId, long limit);

    @Query("SELECT * FROM pantry WHERE userId = :userId AND deleted = 0 AND barcode = :barcode "
            + "LIMIT 1")
    PantryItem findByBarcode(String userId, String barcode);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(PantryItem item);

    /** Red ostaje dok se brisanje ne posalje na Firestore. */
    @Query("UPDATE pantry SET deleted = 1, synced = 0, updatedAt = :now "
            + "WHERE userId = :userId AND id = :id")
    void markDeleted(String userId, String id, long now);

    @Query("UPDATE pantry SET expiryNotified = 1, synced = 0, updatedAt = :now "
            + "WHERE userId = :userId AND id = :id")
    void markNotified(String userId, String id, long now);

    /** updatedAt se provjerava jer je korisnik mogao izmijeniti stavku tokom slanja. */
    @Query("UPDATE pantry SET synced = 1 "
            + "WHERE userId = :userId AND id = :id AND updatedAt = :updatedAt")
    void markSynced(String userId, String id, long updatedAt);

    @Query("DELETE FROM pantry WHERE userId = :userId AND id = :id")
    void remove(String userId, String id);
}
