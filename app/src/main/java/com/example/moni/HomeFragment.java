package com.example.moni;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

public class HomeFragment extends Fragment {

    private HomeViewModel viewModel;
    private ExpenseListAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressList;
    private View layoutError;
    private View layoutEmpty;
    private View layoutFilterPanel;
    private TextView txtEmpty;
    private TextView txtListTitle;
    private TextView txtMonthTotal;
    private TextView txtMonthCount;
    private TextView txtBudgetHint;
    private TextView txtSummaryLabel;
    private LinearProgressIndicator progressBudget;
    private EditText edtSearch;
    private ImageButton btnToggleFilters;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPeriod;
    private ChipGroup chipGroupAmount;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private static final long SEARCH_DEBOUNCE_MS = 300L;
    private boolean firstListAnimation = true;

    private final ActivityResultLauncher<Intent> detailLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != android.app.Activity.RESULT_OK || result.getData() == null) {
                    return;
                }
                String deletedId = result.getData().getStringExtra(ExpenseDetailActivity.EXTRA_DELETED_NOTE_ID);
                if (deletedId != null) {
                    if (adapter.removeNoteById(deletedId)) {
                        viewModel.removeNote(deletedId);
                    } else {
                        viewModel.loadExpenses(false);
                    }
                } else {
                    viewModel.loadExpenses(false);
                }
            });

    private final ActivityResultLauncher<Intent> formLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    viewModel.loadExpenses(false);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        bindViews(view);
        setupRecycler(view);
        setupFilters(view);
        setupSearch();
        swipeRefresh.setColorSchemeResources(R.color.primary);
        swipeRefresh.setOnRefreshListener(() -> viewModel.refreshExpenses());
        view.findViewById(R.id.btnRetry).setOnClickListener(v -> viewModel.loadExpenses(true));
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderState);
        viewModel.loadExpenses(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshSummary();
    }

    @Override
    public void onDestroyView() {
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        super.onDestroyView();
    }

    public void openAddForm() {
        if (getActivity() != null) {
            formLauncher.launch(new Intent(getActivity(), ExpenseFormActivity.class));
        }
    }

    public void refresh() {
        viewModel.loadExpenses(false);
    }

    private void bindViews(View view) {
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        progressList = view.findViewById(R.id.progressList);
        layoutError = view.findViewById(R.id.errorInclude);
        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        layoutFilterPanel = view.findViewById(R.id.layoutFilterPanel);
        txtEmpty = view.findViewById(R.id.txtEmpty);
        txtListTitle = view.findViewById(R.id.txtListTitle);
        txtMonthTotal = view.findViewById(R.id.txtMonthTotal);
        txtMonthCount = view.findViewById(R.id.txtMonthCount);
        txtBudgetHint = view.findViewById(R.id.txtBudgetHint);
        txtSummaryLabel = view.findViewById(R.id.txtSummaryLabel);
        progressBudget = view.findViewById(R.id.progressBudget);
        edtSearch = view.findViewById(R.id.edtSearch);
        btnToggleFilters = view.findViewById(R.id.btnToggleFilters);
        chipGroupCategory = view.findViewById(R.id.chipGroupCategory);
        chipGroupPeriod = view.findViewById(R.id.chipGroupPeriod);
        chipGroupAmount = view.findViewById(R.id.chipGroupAmount);
        AnimationHelper.slideUpFadeIn(view.findViewById(R.id.cardSummary), 0);
    }

    private void setupRecycler(View view) {
        RecyclerView recycler = view.findViewById(R.id.recyclerExpenses);
        adapter = new ExpenseListAdapter(item -> {
            if (item.getId() != null && getActivity() != null) {
                Intent intent = new Intent(getActivity(), ExpenseDetailActivity.class);
                intent.putExtra(ExpenseDetailActivity.EXTRA_NOTE_ID, item.getId());
                detailLauncher.launch(intent);
            }
        });
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        DefaultItemAnimator itemAnimator = new DefaultItemAnimator();
        itemAnimator.setRemoveDuration(280L);
        itemAnimator.setAddDuration(220L);
        recycler.setItemAnimator(itemAnimator);
        recycler.addItemDecoration(new ExpenseDividerDecoration(requireContext()));
        recycler.setItemViewCacheSize(20);
        recycler.setAdapter(adapter);
    }

    private void setupFilters(View view) {
        HomeFilterSetup.FilterListener listener = new HomeFilterSetup.FilterListener() {
            @Override
            public void onPeriodChanged(String period) {
                viewModel.setSelectedPeriod(period);
            }

            @Override
            public void onCategoryChanged(String category) {
                viewModel.setSelectedCategory(category);
            }

            @Override
            public void onAmountRangeChanged(String range) {
                viewModel.setSelectedAmountRange(range);
            }

            @Override
            public void onAdvancedFiltersApplied(ExpenseFilterHelper.FilterOptions options) {
                updateFilterButtonTint();
            }

            @Override
            public void onFilterPanelToggled(boolean open) {
                updateFilterButtonTint();
            }
        };
        HomeFilterSetup.setupPeriodChips(requireContext(), chipGroupPeriod, listener);
        HomeFilterSetup.setupAmountChips(requireContext(), chipGroupAmount, listener);
        HomeFilterSetup.setupCategoryChips(requireContext(), chipGroupCategory, listener);
        HomeFilterSetup.setupFilterPanel(
                (ViewGroup) layoutFilterPanel.getParent(),
                layoutFilterPanel,
                btnToggleFilters,
                view.findViewById(R.id.btnAdvancedFilter),
                viewModel,
                listener);
    }

    private void setupSearch() {
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                searchRunnable = () -> viewModel.setSearchQuery(s.toString());
                searchHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void renderState(HomeUiState state) {
        if (!isAdded() || state == null) {
            return;
        }
        progressList.setVisibility(state.showCenterProgress ? View.VISIBLE : View.GONE);
        swipeRefresh.setRefreshing(state.refreshing);

        if (state.errorMessage != null) {
            layoutError.setVisibility(View.VISIBLE);
            AnimationHelper.fadeIn(layoutError);
            TextView txt = layoutError.findViewById(R.id.txtErrorMessage);
            if (txt != null) {
                txt.setText(state.errorMessage);
            }
            layoutEmpty.setVisibility(View.GONE);
        } else {
            layoutError.setVisibility(View.GONE);
        }

        adapter.setRows(state.rows, firstListAnimation);
        firstListAnimation = false;
        txtListTitle.setText(getString(R.string.expense_ledger) + " · " + state.filteredCount);

        if (state.showEmpty) {
            txtEmpty.setText(state.emptyMessageRes);
            AnimationHelper.fadeIn(layoutEmpty);
        } else {
            layoutEmpty.setVisibility(View.GONE);
        }

        HomeSummaryBinder.bind(requireContext(), state.summary,
                txtMonthTotal, txtMonthCount, txtSummaryLabel, progressBudget, txtBudgetHint);
        updateFilterButtonTint(state.filterActive, state.filterPanelOpen);

        if (state.summary != null && state.summary.showBudget && getActivity() instanceof HomeActivity) {
            ((HomeActivity) getActivity()).updateNotificationBadge();
        }
    }

    private void updateFilterButtonTint() {
        HomeUiState state = viewModel.getUiState().getValue();
        if (state != null) {
            updateFilterButtonTint(state.filterActive, state.filterPanelOpen);
        }
    }

    private void updateFilterButtonTint(boolean filterActive, boolean panelOpen) {
        if (btnToggleFilters == null) {
            return;
        }
        int tint = filterActive || panelOpen ? R.color.primary : R.color.text_secondary;
        btnToggleFilters.setColorFilter(ContextCompat.getColor(requireContext(), tint));
    }
}
