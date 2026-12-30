package rs.ftn.recipeapp.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {PantryItem.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Migration PACKAGE_QUANTITY = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE pantry ADD COLUMN packageQuantity REAL");
        }
    };
    private static volatile AppDatabase instance;

    public abstract PantryDao pantry();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "recipeapp.db")
                            .addMigrations(PACKAGE_QUANTITY).build();
                }
            }
        }
        return instance;
    }
}
