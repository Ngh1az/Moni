package com.example.moni;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import com.google.android.material.chip.ChipGroup;

public final class HomeFilterSetup {

    public interface FilterListener {
        void onPeriodChanged(String period);

        void onCategoryChanged(String category);

        void onAmountRangeChanged(String range);

        void onAdvancedFiltersApplied(ExpenseFilterHelper.FilterOptions options);

        void onFilterPanelToggled(boolean open);
    }

    private HomeFilterSetup() {}

    public static void setupPeriodChips(Context context, ChipGroup chipGroup, FilterListener listener) {
        chipGroup.removeAllViews();
        FilterChipHelper.bindSingleChoice(chipGroup, tag -> {
            listener.onPeriodChanged(tag);
        });
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.period_this_month),
                ExpensePeriodHelper.PERIOD_MONTH, true));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.period_this_week),
                ExpensePeriodHelper.PERIOD_WEEK, false));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.period_all),
                ExpensePeriodHelper.PERIOD_ALL, false));
    }

    public static void setupAmountChips(Context context, ChipGroup chipGroup, FilterListener listener) {
        chipGroup.removeAllViews();
        FilterChipHelper.bindSingleChoice(chipGroup, tag -> listener.onAmountRangeChanged(tag));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.filter_all), AmountRange.ALL, true));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.amount_under_100k),
                AmountRange.UNDER_100K, false));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.amount_100k_500k),
                AmountRange.FROM_100K_500K, false));
        chipGroup.addView(FilterChipHelper.createChip(
                context, context.getString(R.string.amount_over_1m),
                AmountRange.OVER_1M, false));
    }

    public static void setupCategoryChips(Context context, ChipGroup chipGroup, FilterListener listener) {
        chipGroup.removeAllViews();
        FilterChipHelper.bindSingleChoice(chipGroup, tag -> listener.onCategoryChanged(tag));
        chipGroup.addView(FilterChipHelper.createChip(
                context, ExpenseCategories.ALL_LABEL, ExpenseCategories.ALL_LABEL, true));
        for (String cat : ExpenseCategories.all()) {
            chipGroup.addView(FilterChipHelper.createChip(context, cat, cat, false));
        }
    }

    public static void setupFilterPanel(ViewGroup filterParent,
                                        View layoutFilterPanel,
                                        ImageButton btnToggleFilters,
                                        View btnAdvancedFilter,
                                        HomeViewModel viewModel,
                                        FilterListener listener) {
        btnToggleFilters.setOnClickListener(v -> {
            boolean open = !viewModel.isFilterPanelOpen();
            viewModel.setFilterPanelOpen(open);
            AnimationHelper.togglePanel(filterParent, layoutFilterPanel, open);
            btnToggleFilters.animate()
                    .rotation(open ? 180f : 0f)
                    .setDuration(260L)
                    .start();
            AnimationHelper.pressScale(btnToggleFilters);
            listener.onFilterPanelToggled(open);
        });

        btnAdvancedFilter.setOnClickListener(v ->
                AdvancedFilterDialog.show(btnAdvancedFilter.getContext(),
                        viewModel.getFilterOptions(), opts -> {
                            viewModel.applyAdvancedFilters(opts);
                            if (!viewModel.isFilterPanelOpen()) {
                                viewModel.setFilterPanelOpen(true);
                                AnimationHelper.togglePanel(filterParent, layoutFilterPanel, true);
                                btnToggleFilters.animate().rotation(180f).setDuration(260L).start();
                            }
                            listener.onAdvancedFiltersApplied(opts);
                        }));
    }
}
