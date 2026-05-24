package com.example.moni;

import android.content.Context;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public final class FilterChipHelper {

    public interface SelectionCallback {
        void onSelected(String tag);
    }

    private FilterChipHelper() {}

    public static void bindSingleChoice(ChipGroup group, SelectionCallback callback) {
        group.setOnCheckedStateChangeListener((chipGroup, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            Chip chip = chipGroup.findViewById(checkedIds.get(0));
            if (chip != null && chip.getTag() instanceof String) {
                callback.onSelected((String) chip.getTag());
            }
        });
    }

    public static Chip createChip(Context context, String label, String tag, boolean checked) {
        Chip chip = new Chip(context, null, R.style.Widget_Moni_Chip);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(tag);
        chip.setCheckable(true);
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setChecked(checked);
        chip.setChipBackgroundColor(
                ContextCompat.getColorStateList(context, R.color.chip_bg_selector));
        chip.setTextColor(ContextCompat.getColorStateList(context, R.color.chip_text_selector));
        chip.setChipStrokeColor(
                ContextCompat.getColorStateList(context, R.color.chip_stroke_selector));
        chip.setChipStrokeWidth(context.getResources().getDisplayMetrics().density);
        chip.setCheckedIconVisible(false);
        return chip;
    }
}
