package com.example.moni;

import android.content.Context;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FinanceSummaryHelper {

    public static final class Summary {
        public final double income;
        public final double expense;
        public final double balance;

        public Summary(double income, double expense) {
            this.income = income;
            this.expense = expense;
            this.balance = income - expense;
        }
    }

    private FinanceSummaryHelper() {}

    public static Summary summarize(Context context, List<NoteItem> items) {
        double income = 0;
        double expense = 0;
        for (NoteItem item : items) {
            double amount = CurrencyHelper.toDisplayAmount(
                    item.getAmount() != null ? item.getAmount() : 0,
                    item.getCurrency(),
                    context);
            if (TransactionType.isIncome(item.getType())) {
                income += amount;
            } else {
                expense += amount;
            }
        }
        return new Summary(income, expense);
    }
}
