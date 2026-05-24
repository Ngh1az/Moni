package com.example.moni;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import java.util.List;

public final class SettingsToolsHelper {

    private SettingsToolsHelper() {}

    public static void showUsdRateDialog(Fragment fragment) {
        Context ctx = fragment.requireContext();
        EditText edt = new EditText(ctx);
        edt.setInputType(InputType.TYPE_CLASS_NUMBER);
        edt.setText(String.valueOf((long) CurrencyPrefs.getUsdRate(ctx)));
        int pad = (int) (16 * ctx.getResources().getDisplayMetrics().density);
        edt.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.usd_rate)
                .setView(edt)
                .setPositiveButton(R.string.save, (d, w) -> {
                    try {
                        double rate = Double.parseDouble(edt.getText().toString().trim());
                        CurrencyPrefs.setUsdRate(ctx, rate);
                        Toast.makeText(ctx, R.string.usd_rate_saved, Toast.LENGTH_SHORT).show();
                    } catch (NumberFormatException e) {
                        Toast.makeText(ctx, R.string.amount_invalid, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static void exportCsv(Fragment fragment, List<NoteItem> notes) {
        ExportHelper.shareCsvMonth(fragment.requireContext(), notes);
    }

    public static void exportReport(Fragment fragment, List<NoteItem> notes) {
        ExportHelper.sharePdfMonth(fragment.requireContext(), notes);
    }
}
