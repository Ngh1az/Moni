package com.example.moni;

import android.app.DatePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.chip.ChipGroup;

import java.util.Calendar;

public final class AdvancedFilterDialog {

    public interface Callback {
        void onApply(ExpenseFilterHelper.FilterOptions options);
    }

    private AdvancedFilterDialog() {}

    public static void show(Context context, ExpenseFilterHelper.FilterOptions current, Callback callback) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_advanced_filter, null);
        ChipGroup chipType = view.findViewById(R.id.chipGroupFilterType);
        ChipGroup chipCurrency = view.findViewById(R.id.chipGroupFilterCurrency);
        TextView txtFrom = view.findViewById(R.id.txtDateFrom);
        TextView txtTo = view.findViewById(R.id.txtDateTo);

        long[] fromMillis = {current.dateFromMillis};
        long[] toMillis = {current.dateToMillis};
        String[] type = {current.transactionType != null ? current.transactionType : "all"};
        String[] currency = {current.currencyFilter != null ? current.currencyFilter : "all"};

        chipType.addView(FilterChipHelper.createChip(context, context.getString(R.string.filter_all), "all",
                "all".equals(type[0])));
        chipType.addView(FilterChipHelper.createChip(context, context.getString(R.string.type_expense),
                TransactionType.EXPENSE, TransactionType.EXPENSE.equalsIgnoreCase(type[0])));
        chipType.addView(FilterChipHelper.createChip(context, context.getString(R.string.type_income),
                TransactionType.INCOME, TransactionType.INCOME.equalsIgnoreCase(type[0])));
        FilterChipHelper.bindSingleChoice(chipType, tag -> type[0] = tag);

        chipCurrency.addView(FilterChipHelper.createChip(context, context.getString(R.string.filter_all), "all",
                "all".equals(currency[0])));
        chipCurrency.addView(FilterChipHelper.createChip(context, CurrencyHelper.VND, CurrencyHelper.VND,
                CurrencyHelper.VND.equals(currency[0])));
        chipCurrency.addView(FilterChipHelper.createChip(context, CurrencyHelper.USD, CurrencyHelper.USD,
                CurrencyHelper.USD.equals(currency[0])));
        FilterChipHelper.bindSingleChoice(chipCurrency, tag -> currency[0] = tag);

        txtFrom.setText(fromMillis[0] > 0
                ? ExpenseDateHelper.formatDay(fromMillis[0])
                : context.getString(R.string.filter_date_any));
        txtTo.setText(toMillis[0] > 0
                ? ExpenseDateHelper.formatDay(toMillis[0])
                : context.getString(R.string.filter_date_any));

        txtFrom.setOnClickListener(v -> pickDate(context, fromMillis, txtFrom));
        txtTo.setOnClickListener(v -> pickDate(context, toMillis, txtTo));
        view.findViewById(R.id.btnClearDates).setOnClickListener(v -> {
            fromMillis[0] = 0;
            toMillis[0] = 0;
            txtFrom.setText(R.string.filter_date_any);
            txtTo.setText(R.string.filter_date_any);
        });

        new AlertDialog.Builder(context)
                .setTitle(R.string.advanced_filter)
                .setView(view)
                .setPositiveButton(R.string.apply_filter, (d, w) -> {
                    ExpenseFilterHelper.FilterOptions opts = new ExpenseFilterHelper.FilterOptions();
                    opts.category = current.category;
                    opts.searchQuery = current.searchQuery;
                    opts.amountRange = current.amountRange;
                    opts.transactionType = type[0];
                    opts.currencyFilter = currency[0];
                    opts.dateFromMillis = fromMillis[0];
                    opts.dateToMillis = toMillis[0] > 0 ? endOfDay(toMillis[0]) : 0;
                    callback.onApply(opts);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void pickDate(Context context, long[] holder, TextView label) {
        Calendar cal = Calendar.getInstance();
        if (holder[0] > 0) {
            cal.setTimeInMillis(holder[0]);
        }
        new DatePickerDialog(context, (picker, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            holder[0] = picked.getTimeInMillis();
            label.setText(ExpenseDateHelper.formatDay(holder[0]));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private static long endOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }
}
