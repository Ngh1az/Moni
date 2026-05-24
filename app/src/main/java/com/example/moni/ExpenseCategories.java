package com.example.moni;

import android.content.Context;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ExpenseCategories {

    public static final String ALL_LABEL = "Tất cả";
    public static final String OTHER = "Khác";

    private static final String[] CATEGORIES = {
            "Ăn uống", "Di chuyển", "Mua sắm", "Giải trí",
            "Hóa đơn", "Sức khỏe", "Giáo dục", OTHER
    };

    private static final Map<String, Integer> COLOR_MAP = new HashMap<>();
    private static final Map<String, Integer> ICON_MAP = new HashMap<>();

    static {
        COLOR_MAP.put("Ăn uống", R.color.cat_food);
        COLOR_MAP.put("Di chuyển", R.color.cat_transport);
        COLOR_MAP.put("Mua sắm", R.color.cat_shopping);
        COLOR_MAP.put("Giải trí", R.color.cat_entertainment);
        COLOR_MAP.put("Hóa đơn", R.color.cat_bills);
        COLOR_MAP.put("Sức khỏe", R.color.cat_health);
        COLOR_MAP.put("Giáo dục", R.color.cat_education);
        COLOR_MAP.put(OTHER, R.color.cat_other);
        COLOR_MAP.put("Cà phê", R.color.cat_food);

        ICON_MAP.put("Ăn uống", R.drawable.ic_cat_food);
        ICON_MAP.put("Di chuyển", R.drawable.ic_cat_transport);
        ICON_MAP.put("Mua sắm", R.drawable.ic_cat_shopping);
        ICON_MAP.put("Giải trí", R.drawable.ic_cat_entertainment);
        ICON_MAP.put("Hóa đơn", R.drawable.ic_cat_bills);
        ICON_MAP.put("Sức khỏe", R.drawable.ic_cat_health);
        ICON_MAP.put("Giáo dục", R.drawable.ic_cat_education);
        ICON_MAP.put(OTHER, R.drawable.ic_cat_other);
    }

    private ExpenseCategories() {}

    public static List<String> all() {
        return Arrays.asList(CATEGORIES);
    }

    public static String[] spinnerLabels() {
        return CATEGORIES;
    }

    /** Gom danh mục cũ / tự nhập về danh mục chuẩn */
    @NonNull
    public static String normalize(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return OTHER;
        }
        String t = raw.trim();
        for (String c : CATEGORIES) {
            if (c.equalsIgnoreCase(t)) {
                return c;
            }
        }
        if (t.toLowerCase().contains("cà phê") || t.toLowerCase().contains("ăn")) {
            return "Ăn uống";
        }
        if (t.toLowerCase().contains("grab") || t.toLowerCase().contains("xe")) {
            return "Di chuyển";
        }
        return OTHER;
    }

    @ColorInt
    public static int colorFor(Context context, String category) {
        String key = normalize(category);
        Integer res = COLOR_MAP.get(key);
        if (res == null) {
            res = R.color.cat_other;
        }
        return context.getColor(res);
    }

    public static int iconFor(String category) {
        String key = normalize(category);
        Integer res = ICON_MAP.get(key);
        return res != null ? res : R.drawable.ic_cat_other;
    }

    public static int[] chartColorResIds() {
        int[] ids = new int[CATEGORIES.length];
        for (int i = 0; i < CATEGORIES.length; i++) {
            Integer res = COLOR_MAP.get(CATEGORIES[i]);
            ids[i] = res != null ? res : R.color.cat_other;
        }
        return ids;
    }
}
