package com.example.moni;

import java.util.List;

public final class HomeUiState {

    public final List<ExpenseListAdapter.Row> rows;
    public final int filteredCount;
    public final boolean showCenterProgress;
    public final boolean refreshing;
    public final String errorMessage;
    public final boolean showEmpty;
    public final int emptyMessageRes;
    public final SummaryState summary;
    public final boolean filterActive;
    public final boolean filterPanelOpen;

    public HomeUiState(List<ExpenseListAdapter.Row> rows,
                       int filteredCount,
                       boolean showCenterProgress,
                       boolean refreshing,
                       String errorMessage,
                       boolean showEmpty,
                       int emptyMessageRes,
                       SummaryState summary,
                       boolean filterActive,
                       boolean filterPanelOpen) {
        this.rows = rows;
        this.filteredCount = filteredCount;
        this.showCenterProgress = showCenterProgress;
        this.refreshing = refreshing;
        this.errorMessage = errorMessage;
        this.showEmpty = showEmpty;
        this.emptyMessageRes = emptyMessageRes;
        this.summary = summary;
        this.filterActive = filterActive;
        this.filterPanelOpen = filterPanelOpen;
    }

    public static HomeUiState initial() {
        return new HomeUiState(
                List.of(), 0, true, false, null, false,
                R.string.empty_expenses_title, SummaryState.empty(), false, false);
    }

    public HomeUiState copyWith(List<ExpenseListAdapter.Row> rows,
                                int filteredCount,
                                boolean showCenterProgress,
                                boolean refreshing,
                                String errorMessage,
                                boolean showEmpty,
                                int emptyMessageRes,
                                SummaryState summary,
                                boolean filterActive,
                                boolean filterPanelOpen) {
        return new HomeUiState(rows, filteredCount, showCenterProgress, refreshing,
                errorMessage, showEmpty, emptyMessageRes, summary, filterActive, filterPanelOpen);
    }

    public static final class SummaryState {
        public final String monthTotal;
        public final String monthCount;
        public final String summaryLabel;
        public final boolean showBudget;
        public final int budgetProgress;
        public final int budgetIndicatorColorRes;
        public final String budgetHint;
        public final int budgetHintColorRes;
        public final double expenseTotal;
        public final long budget;
        public final String widgetExpenseText;

        public SummaryState(String monthTotal, String monthCount, String summaryLabel,
                            boolean showBudget, int budgetProgress, int budgetIndicatorColorRes,
                            String budgetHint, int budgetHintColorRes,
                            double expenseTotal, long budget, String widgetExpenseText) {
            this.monthTotal = monthTotal;
            this.monthCount = monthCount;
            this.summaryLabel = summaryLabel;
            this.showBudget = showBudget;
            this.budgetProgress = budgetProgress;
            this.budgetIndicatorColorRes = budgetIndicatorColorRes;
            this.budgetHint = budgetHint;
            this.budgetHintColorRes = budgetHintColorRes;
            this.expenseTotal = expenseTotal;
            this.budget = budget;
            this.widgetExpenseText = widgetExpenseText;
        }

        public static SummaryState empty() {
            return new SummaryState("", "", "", false, 0, R.color.white,
                    "", R.color.on_gradient_muted, 0, 0, "");
        }
    }
}
