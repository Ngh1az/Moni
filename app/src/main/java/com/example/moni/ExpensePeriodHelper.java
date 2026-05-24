package com.example.moni;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public final class ExpensePeriodHelper {

    public static final String PERIOD_MONTH = "month";
    public static final String PERIOD_WEEK = "week";
    public static final String PERIOD_ALL = "all";

    private ExpensePeriodHelper() {}

    @NonNull
    public static List<NoteItem> filterByPeriod(@Nullable List<NoteItem> source, @NonNull String period) {
        List<NoteItem> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        if (PERIOD_ALL.equals(period)) {
            result.addAll(source);
            return result;
        }

        Calendar now = Calendar.getInstance();
        long startMillis;
        if (PERIOD_WEEK.equals(period)) {
            Calendar weekStart = (Calendar) now.clone();
            weekStart.set(Calendar.DAY_OF_WEEK, weekStart.getFirstDayOfWeek());
            weekStart.set(Calendar.HOUR_OF_DAY, 0);
            weekStart.set(Calendar.MINUTE, 0);
            weekStart.set(Calendar.SECOND, 0);
            weekStart.set(Calendar.MILLISECOND, 0);
            startMillis = weekStart.getTimeInMillis();
        } else {
            Calendar monthStart = (Calendar) now.clone();
            monthStart.set(Calendar.DAY_OF_MONTH, 1);
            monthStart.set(Calendar.HOUR_OF_DAY, 0);
            monthStart.set(Calendar.MINUTE, 0);
            monthStart.set(Calendar.SECOND, 0);
            monthStart.set(Calendar.MILLISECOND, 0);
            startMillis = monthStart.getTimeInMillis();
        }

        for (NoteItem item : source) {
            if (ExpenseDateHelper.parseMillis(item.getCreatedAt()) >= startMillis) {
                result.add(item);
            }
        }
        return result;
    }

    public static double sumAmounts(@NonNull Context context, @NonNull List<NoteItem> items) {
        double total = 0;
        for (NoteItem item : items) {
            double amount = item.getAmount() != null ? item.getAmount() : 0;
            total += CurrencyHelper.toDisplayAmount(amount, item.getCurrency(), context);
        }
        return total;
    }

    @NonNull
    public static List<NoteItem> currentMonth(@Nullable List<NoteItem> source) {
        return filterByPeriod(source, PERIOD_MONTH);
    }

    @NonNull
    public static List<NoteItem> previousMonth(@Nullable List<NoteItem> source) {
        List<NoteItem> result = new ArrayList<>();
        if (source == null) return result;
        Calendar now = Calendar.getInstance();
        Calendar start = (Calendar) now.clone();
        start.add(Calendar.MONTH, -1);
        start.set(Calendar.DAY_OF_MONTH, 1);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = (Calendar) start.clone();
        end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
        end.set(Calendar.MILLISECOND, 999);
        long startMs = start.getTimeInMillis();
        long endMs = end.getTimeInMillis();
        for (NoteItem item : source) {
            long ms = ExpenseDateHelper.parseMillis(item.getCreatedAt());
            if (ms >= startMs && ms <= endMs) {
                result.add(item);
            }
        }
        return result;
    }

    public static double sumExpenses(@NonNull Context context, @NonNull List<NoteItem> items) {
        double total = 0;
        for (NoteItem item : items) {
            if (TransactionType.isIncome(item.getType())) continue;
            double amount = item.getAmount() != null ? item.getAmount() : 0;
            total += CurrencyHelper.toDisplayAmount(amount, item.getCurrency(), context);
        }
        return total;
    }

    @NonNull
    public static List<MonthExpense> lastMonthsExpense(@NonNull Context context,
                                                       @Nullable List<NoteItem> source, int count) {
        List<MonthExpense> result = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        for (int i = count - 1; i >= 0; i--) {
            Calendar monthStart = (Calendar) cal.clone();
            monthStart.add(Calendar.MONTH, -i);
            monthStart.set(Calendar.DAY_OF_MONTH, 1);
            monthStart.set(Calendar.HOUR_OF_DAY, 0);
            monthStart.set(Calendar.MINUTE, 0);
            monthStart.set(Calendar.SECOND, 0);
            monthStart.set(Calendar.MILLISECOND, 0);
            Calendar monthEnd = (Calendar) monthStart.clone();
            monthEnd.set(Calendar.DAY_OF_MONTH, monthEnd.getActualMaximum(Calendar.DAY_OF_MONTH));
            monthEnd.set(Calendar.HOUR_OF_DAY, 23);
            monthEnd.set(Calendar.MINUTE, 59);
            monthEnd.set(Calendar.SECOND, 59);
            monthEnd.set(Calendar.MILLISECOND, 999);
            long startMs = monthStart.getTimeInMillis();
            long endMs = monthEnd.getTimeInMillis();
            double expense = 0;
            if (source != null) {
                for (NoteItem item : source) {
                    if (TransactionType.isIncome(item.getType())) continue;
                    long ms = ExpenseDateHelper.parseMillis(item.getCreatedAt());
                    if (ms >= startMs && ms <= endMs) {
                        double amount = item.getAmount() != null ? item.getAmount() : 0;
                        expense += CurrencyHelper.toDisplayAmount(amount, item.getCurrency(), context);
                    }
                }
            }
            String label = (monthStart.get(Calendar.MONTH) + 1) + "/" + monthStart.get(Calendar.YEAR);
            result.add(new MonthExpense(label, expense));
        }
        return result;
    }

    public static final class MonthExpense {
        public final String label;
        public final double amount;

        public MonthExpense(String label, double amount) {
            this.label = label;
            this.amount = amount;
        }
    }
}
