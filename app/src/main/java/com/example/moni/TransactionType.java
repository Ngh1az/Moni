package com.example.moni;

public final class TransactionType {

    public static final String EXPENSE = "EXPENSE";
    public static final String INCOME = "INCOME";

    private TransactionType() {}

    public static String normalize(String raw) {
        if (INCOME.equalsIgnoreCase(raw)) {
            return INCOME;
        }
        return EXPENSE;
    }

    public static boolean isIncome(String type) {
        return INCOME.equals(normalize(type));
    }
}
