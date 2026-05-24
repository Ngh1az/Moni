package com.example.moni;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyHelper {

    public static final String VND = "VND";
    public static final String USD = "USD";
    public static final double DEFAULT_USD_RATE = 25_000.0;
    /** Tối đa 15 chữ số VND (~999 nghìn tỷ). */
    public static final int MAX_VND_DIGITS = 15;
    private static final BigDecimal MAX_VND_AMOUNT = new BigDecimal("999999999999999");
    public static final double MAX_USD_AMOUNT = 999_999_999.99;

    private CurrencyHelper() {}

    @NonNull
    public static String normalize(@Nullable String currency) {
        if (USD.equalsIgnoreCase(currency)) {
            return USD;
        }
        return VND;
    }

    public static double convert(
            double amount,
            @Nullable String fromCurrency,
            @Nullable String toCurrency,
            @NonNull Context context) {
        String from = normalize(fromCurrency);
        String to = normalize(toCurrency);
        if (from.equals(to)) {
            return amount;
        }
        double rate = CurrencyPrefs.getUsdRate(context);
        if (VND.equals(from) && USD.equals(to)) {
            return amount / rate;
        }
        return amount * rate;
    }

    public static double toDisplayAmount(
            double amount,
            @Nullable String noteCurrency,
            @NonNull Context context) {
        return convert(amount, noteCurrency, CurrencyPrefs.getDisplayCurrency(context), context);
    }

    @NonNull
    public static String format(@NonNull Context context, double amount, @Nullable String currency) {
        String code = normalize(currency);
        if (USD.equals(code)) {
            NumberFormat fmt = NumberFormat.getNumberInstance(Locale.US);
            fmt.setMinimumFractionDigits(2);
            fmt.setMaximumFractionDigits(2);
            return "$" + fmt.format(amount);
        }
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        fmt.setMaximumFractionDigits(0);
        return fmt.format(amount) + " đ";
    }

    @NonNull
    public static String formatDisplay(@NonNull Context context, double amount) {
        return format(context, amount, CurrencyPrefs.getDisplayCurrency(context));
    }

    @NonNull
    public static String formatExpense(@NonNull Context context, double amount, @Nullable String currency) {
        return "-" + format(context, amount, currency);
    }

    @NonNull
    public static String label(@Nullable String currency) {
        return USD.equals(normalize(currency)) ? "USD" : "VND";
    }

    public static double parseAmount(@NonNull String raw, @Nullable String currency) {
        String cleaned = raw.trim().replace(" ", "");
        if (VND.equals(normalize(currency))) {
            cleaned = cleaned.replace(".", "").replace(",", "");
            if (cleaned.isEmpty()) {
                throw new NumberFormatException("empty");
            }
            if (!cleaned.matches("\\d+")) {
                throw new NumberFormatException("invalid");
            }
            if (cleaned.length() > MAX_VND_DIGITS) {
                throw new NumberFormatException("too large");
            }
            BigDecimal value = new BigDecimal(cleaned);
            if (value.compareTo(MAX_VND_AMOUNT) > 0) {
                throw new NumberFormatException("too large");
            }
            return value.doubleValue();
        }
        cleaned = cleaned.replace(",", "");
        double value = Double.parseDouble(cleaned);
        if (!Double.isFinite(value) || value > MAX_USD_AMOUNT) {
            throw new NumberFormatException("too large");
        }
        return value;
    }

    @NonNull
    public static String sanitizeVndDigits(@NonNull String digits) {
        String cleaned = digits.replaceAll("[^0-9]", "");
        if (cleaned.length() > MAX_VND_DIGITS) {
            return cleaned.substring(0, MAX_VND_DIGITS);
        }
        return cleaned;
    }

    @NonNull
    public static String formatVndInput(@NonNull String digitsOnly) {
        String digits = sanitizeVndDigits(digitsOnly);
        if (digits.isEmpty()) {
            return "";
        }
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        fmt.setMaximumFractionDigits(0);
        fmt.setGroupingUsed(true);
        return fmt.format(new BigDecimal(digits));
    }

    @NonNull
    public static String formatVndAmount(double amount) {
        if (amount <= 0 || !Double.isFinite(amount)) {
            return "";
        }
        BigDecimal value = BigDecimal.valueOf(amount);
        if (value.compareTo(MAX_VND_AMOUNT) > 0) {
            value = MAX_VND_AMOUNT;
        }
        return formatVndInput(value.toBigInteger().toString());
    }
}
