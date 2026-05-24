package com.example.moni;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final TransactionRepository repository;
    private final MutableLiveData<HomeUiState> uiState =
            new MutableLiveData<>(HomeUiState.initial());

    private final List<NoteItem> allItems = new ArrayList<>();
    private final ExpenseFilterHelper.FilterOptions filterOptions =
            new ExpenseFilterHelper.FilterOptions();

    private String selectedCategory = ExpenseCategories.ALL_LABEL;
    private String selectedPeriod = ExpensePeriodHelper.PERIOD_MONTH;
    private String selectedAmountRange = AmountRange.ALL;
    private String searchQuery = "";
    private boolean filterPanelOpen;
    private boolean firstLoad = true;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        repository = TransactionRepositoryImpl.getInstance();
    }

    public LiveData<HomeUiState> getUiState() {
        return uiState;
    }

    public ExpenseFilterHelper.FilterOptions getFilterOptions() {
        return filterOptions;
    }

    public boolean isFilterPanelOpen() {
        return filterPanelOpen;
    }

    public void setFilterPanelOpen(boolean open) {
        filterPanelOpen = open;
        publishFiltered(false);
    }

    public void setSelectedPeriod(String period) {
        selectedPeriod = period;
        publishFiltered(false);
    }

    public void setSelectedCategory(String category) {
        selectedCategory = category;
        publishFiltered(false);
    }

    public void setSelectedAmountRange(String range) {
        selectedAmountRange = range;
        publishFiltered(false);
    }

    public void setSearchQuery(String query) {
        searchQuery = query != null ? query : "";
        publishFiltered(false);
    }

    public void applyAdvancedFilters(ExpenseFilterHelper.FilterOptions options) {
        filterOptions.transactionType = options.transactionType;
        filterOptions.currencyFilter = options.currencyFilter;
        filterOptions.dateFromMillis = options.dateFromMillis;
        filterOptions.dateToMillis = options.dateToMillis;
        publishFiltered(false);
    }

    public void refreshExpenses() {
        HomeUiState current = uiState.getValue();
        if (current != null) {
            uiState.setValue(current.copyWith(current.rows, current.filteredCount,
                    current.showCenterProgress, true, current.errorMessage,
                    current.showEmpty, current.emptyMessageRes, current.summary,
                    current.filterActive, filterPanelOpen));
        }
        loadExpenses(false);
    }

    public void loadExpenses(boolean showCenterProgress) {
        Context context = getApplication();
        HomeUiState current = uiState.getValue();
        if (current == null) {
            current = HomeUiState.initial();
        }

        if (showCenterProgress) {
            uiState.setValue(current.copyWith(current.rows, current.filteredCount, true,
                    current.refreshing, null, current.showEmpty, current.emptyMessageRes,
                    current.summary, current.filterActive, filterPanelOpen));
        }

        List<NoteItem> cached = repository.loadOffline(context);
        if (!cached.isEmpty()) {
            allItems.clear();
            allItems.addAll(cached);
            publishFiltered(false);
            HomeUiState afterCache = uiState.getValue();
            if (afterCache != null) {
                uiState.setValue(afterCache.copyWith(afterCache.rows, afterCache.filteredCount,
                        false, afterCache.refreshing, afterCache.errorMessage,
                        afterCache.showEmpty, afterCache.emptyMessageRes,
                        afterCache.summary, afterCache.filterActive, filterPanelOpen));
            }
        }

        ApiHelper.withToken(
                () -> repository.syncAndFetch(context, new TransactionRepository.FetchCallback() {
                    @Override
                    public void onSuccess(List<NoteItem> items) {
                        HomeUiState state = uiState.getValue();
                        if (state == null) {
                            return;
                        }
                        allItems.clear();
                        allItems.addAll(items);
                        publishFiltered(firstLoad);
                        firstLoad = false;
                        HomeUiState updated = uiState.getValue();
                        if (updated != null) {
                            uiState.setValue(updated.copyWith(updated.rows, updated.filteredCount,
                                    false, false, null, updated.showEmpty, updated.emptyMessageRes,
                                    updated.summary, updated.filterActive, filterPanelOpen));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        HomeUiState state = uiState.getValue();
                        if (state == null) {
                            return;
                        }
                        List<NoteItem> offline = repository.loadOffline(context);
                        allItems.clear();
                        allItems.addAll(offline);
                        publishFiltered(false);
                        HomeUiState updated = uiState.getValue();
                        if (updated == null) {
                            return;
                        }
                        String error = offline.isEmpty() ? message : null;
                        uiState.setValue(updated.copyWith(updated.rows, updated.filteredCount,
                                false, false, error, updated.showEmpty, updated.emptyMessageRes,
                                updated.summary, updated.filterActive, filterPanelOpen));
                    }
                }),
                message -> {
                    List<NoteItem> offline = repository.loadOffline(context);
                    if (!offline.isEmpty()) {
                        allItems.clear();
                        allItems.addAll(offline);
                        publishFiltered(false);
                        HomeUiState updated = uiState.getValue();
                        if (updated != null) {
                            uiState.setValue(updated.copyWith(updated.rows, updated.filteredCount,
                                    false, false, null, updated.showEmpty, updated.emptyMessageRes,
                                    updated.summary, updated.filterActive, filterPanelOpen));
                        }
                        return;
                    }
                    HomeUiState state = uiState.getValue();
                    if (state != null) {
                        uiState.setValue(state.copyWith(state.rows, state.filteredCount,
                                false, false, message, state.showEmpty, state.emptyMessageRes,
                                state.summary, state.filterActive, filterPanelOpen));
                    }
                });
    }

    public void refreshSummary() {
        publishFiltered(false);
    }

    public void removeNote(String noteId) {
        if (noteId == null) {
            return;
        }
        repository.delete(getApplication(), noteId, new TransactionRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                allItems.clear();
                allItems.addAll(repository.loadOffline(getApplication()));
                publishFiltered(false);
            }

            @Override
            public void onError(String message) {
                allItems.clear();
                allItems.addAll(repository.loadOffline(getApplication()));
                publishFiltered(false);
            }
        });
    }

    public boolean removeNoteFromAdapter(String noteId) {
        removeNote(noteId);
        return true;
    }

    private void publishFiltered(boolean animateList) {
        Context context = getApplication();
        List<NoteItem> periodFiltered =
                ExpensePeriodHelper.filterByPeriod(allItems, selectedPeriod);
        filterOptions.category = selectedCategory;
        filterOptions.searchQuery = searchQuery;
        filterOptions.amountRange = selectedAmountRange;
        List<NoteItem> filtered = ExpenseFilterHelper.filter(context, periodFiltered, filterOptions);

        List<ExpenseListAdapter.Row> rows =
                ExpenseDateHelper.buildGroupedRows(context, filtered);
        boolean empty = filtered.isEmpty();
        int emptyRes = empty && !allItems.isEmpty()
                ? R.string.empty_expenses
                : R.string.empty_expenses_title;

        HomeUiState current = uiState.getValue();
        if (current == null) {
            current = HomeUiState.initial();
        }

        uiState.setValue(current.copyWith(
                rows,
                filtered.size(),
                current.showCenterProgress,
                current.refreshing,
                allItems.isEmpty() ? current.errorMessage : null,
                empty,
                emptyRes,
                buildSummary(context),
                hasActiveFilters(),
                filterPanelOpen));
    }

    private HomeUiState.SummaryState buildSummary(Context context) {
        List<NoteItem> monthItems = ExpensePeriodHelper.currentMonth(allItems);
        FinanceSummaryHelper.Summary summary =
                FinanceSummaryHelper.summarize(context, monthItems);

        Calendar cal = Calendar.getInstance();
        String summaryLabel = context.getString(R.string.month_balance_format,
                cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR));

        long budget = BudgetPrefs.getMonthlyBudget(context);
        double expenseTotal = summary.expense;

        if (budget > 0) {
            boolean overBudget = expenseTotal > budget;
            int progress = (int) Math.min(100, (expenseTotal / budget) * 100);
            String budgetHint;
            int hintColor;
            if (overBudget) {
                budgetHint = context.getString(R.string.budget_over_format,
                        CurrencyHelper.formatDisplay(context, expenseTotal - budget));
                hintColor = R.color.warning;
            } else {
                budgetHint = context.getString(R.string.budget_used_format,
                        CurrencyHelper.formatDisplay(context, expenseTotal),
                        CurrencyHelper.formatDisplay(context, budget));
                hintColor = R.color.on_gradient_muted;
            }
            BudgetAlertHelper.checkAndNotify(context, expenseTotal, budget);
            return new HomeUiState.SummaryState(
                    CurrencyHelper.formatDisplay(context, summary.balance),
                    context.getString(R.string.balance_detail_format,
                            CurrencyHelper.formatDisplay(context, summary.income),
                            CurrencyHelper.formatDisplay(context, summary.expense)),
                    summaryLabel,
                    true,
                    progress,
                    overBudget ? R.color.warning : R.color.white,
                    budgetHint,
                    hintColor,
                    expenseTotal,
                    budget,
                    CurrencyHelper.formatDisplay(context, summary.expense));
        }

        return new HomeUiState.SummaryState(
                CurrencyHelper.formatDisplay(context, summary.balance),
                context.getString(R.string.balance_detail_format,
                        CurrencyHelper.formatDisplay(context, summary.income),
                        CurrencyHelper.formatDisplay(context, summary.expense)),
                summaryLabel,
                false, 0, R.color.white, "", R.color.on_gradient_muted,
                expenseTotal, 0,
                CurrencyHelper.formatDisplay(context, summary.expense));
    }

    private boolean hasActiveFilters() {
        return !ExpenseCategories.ALL_LABEL.equals(selectedCategory)
                || !AmountRange.ALL.equals(selectedAmountRange)
                || ExpenseFilterHelper.hasAdvancedFilters(filterOptions);
    }
}
