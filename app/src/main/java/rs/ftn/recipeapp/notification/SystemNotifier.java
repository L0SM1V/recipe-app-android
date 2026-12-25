package rs.ftn.recipeapp.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import rs.ftn.recipeapp.MainActivity;
import rs.ftn.recipeapp.R;

public final class SystemNotifier {
    public static final String EXTRA_OPEN_NOTIFICATIONS = "open_notifications";
    private static final String CHANNEL_ID = "general";

    private SystemNotifier() {}

    public static void show(Context context, int id, String title, String message) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel(CHANNEL_ID,
                            context.getString(R.string.notification_channel),
                            NotificationManager.IMPORTANCE_HIGH));
        }
        Intent intent = new Intent(context, MainActivity.class)
                .putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationManagerCompat.from(context).notify(id,
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notifications)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setContentIntent(pending)
                        .setAutoCancel(true)
                        .build());
    }
}