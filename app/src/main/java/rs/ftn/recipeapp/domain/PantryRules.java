package rs.ftn.recipeapp.domain;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class PantryRules {
    public static final String[] UNITS = {"g", "kg", "ml", "l", "kom", "kašika", "kašičica"};
    private static final int WARNING_DAYS = 7;

    private PantryRules() {}

    /** Prazan tekst je dozvoljen i vraca null. Prihvata zarez i tacku. */
    public static Double parseQuantity(String text) {
        String value = text.trim().replace(',', '.');
        if (value.isEmpty()) return null;
        double quantity = Double.parseDouble(value);
        if (quantity <= 0) throw new NumberFormatException(text);
        return quantity;
    }

    public static String formatQuantity(double quantity) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setDecimalSeparator(',');
        return new DecimalFormat("0.##", symbols).format(quantity);
    }

    public static String formatDate(long date) {
        return new SimpleDateFormat("dd.MM.yyyy.", Locale.ROOT).format(new Date(date));
    }

    public static long startOfDay(long time) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(time);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    public static boolean isExpired(long expiryDate, long now) {
        return expiryDate < startOfDay(now);
    }

    public static long warningLimit(long now) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(startOfDay(now));
        calendar.add(Calendar.DAY_OF_MONTH, WARNING_DAYS);
        return calendar.getTimeInMillis();
    }
}
