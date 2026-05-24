package com.example.moni;



import android.os.Bundle;

import android.view.LayoutInflater;

import android.view.View;

import android.view.ViewGroup;

import android.widget.ProgressBar;

import android.widget.TextView;



import androidx.annotation.NonNull;

import androidx.annotation.Nullable;

import androidx.fragment.app.Fragment;

import androidx.recyclerview.widget.LinearLayoutManager;

import androidx.recyclerview.widget.RecyclerView;



import com.github.mikephil.charting.charts.BarChart;

import com.github.mikephil.charting.charts.PieChart;

import com.google.android.material.card.MaterialCardView;

import com.google.android.material.chip.ChipGroup;



import java.util.ArrayList;

import java.util.LinkedHashMap;

import java.util.List;

import java.util.Map;



import retrofit2.Call;

import retrofit2.Callback;

import retrofit2.Response;



public class RecordsFragment extends Fragment {



    private TextView txtTotalAmount;

    private TextView txtTransactionCount;

    private TextView txtMonthCompare;

    private CategoryStatAdapter adapter;

    private ProgressBar progressRecords;

    private View errorLayout;

    private TextView txtEmpty;

    private PieChart pieChart;

    private BarChart barChart;

    private com.github.mikephil.charting.charts.LineChart lineChart;

    private MaterialCardView cardPieChart;

    private MaterialCardView cardBarChart;

    private MaterialCardView cardLineChart;

    private ChipGroup chipGroupStatsPeriod;

    private String selectedPeriod = ExpensePeriodHelper.PERIOD_MONTH;

    private List<NoteItem> allNotes = new ArrayList<>();



    @Nullable

    @Override

    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,

                             @Nullable Bundle savedInstanceState) {

        return inflater.inflate(R.layout.fragment_records, container, false);

    }



    @Override

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        txtTotalAmount = view.findViewById(R.id.txtTotalAmount);

        txtTransactionCount = view.findViewById(R.id.txtTransactionCount);

        txtMonthCompare = view.findViewById(R.id.txtMonthCompare);

        progressRecords = view.findViewById(R.id.progressRecords);

        errorLayout = view.findViewById(R.id.recordsErrorInclude);

        txtEmpty = view.findViewById(R.id.txtRecordsEmpty);

        pieChart = view.findViewById(R.id.pieChart);

        barChart = view.findViewById(R.id.barChart);

        lineChart = view.findViewById(R.id.lineChart);

        cardPieChart = view.findViewById(R.id.cardPieChart);

        cardBarChart = view.findViewById(R.id.cardBarChart);

        cardLineChart = view.findViewById(R.id.cardLineChart);

        chipGroupStatsPeriod = view.findViewById(R.id.chipGroupStatsPeriod);

        RecyclerView recycler = view.findViewById(R.id.recyclerCategories);

        adapter = new CategoryStatAdapter();

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        recycler.setAdapter(adapter);

        setupPeriodChips();

        view.findViewById(R.id.btnRetry).setOnClickListener(v -> loadStats(true));

    }



    private void setupPeriodChips() {

        chipGroupStatsPeriod.removeAllViews();

        FilterChipHelper.bindSingleChoice(chipGroupStatsPeriod, tag -> {

            selectedPeriod = tag;

            bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));

        });

        chipGroupStatsPeriod.addView(FilterChipHelper.createChip(

                requireContext(), getString(R.string.period_this_month),

                ExpensePeriodHelper.PERIOD_MONTH, true));

        chipGroupStatsPeriod.addView(FilterChipHelper.createChip(

                requireContext(), getString(R.string.period_this_week),

                ExpensePeriodHelper.PERIOD_WEEK, false));

        chipGroupStatsPeriod.addView(FilterChipHelper.createChip(

                requireContext(), getString(R.string.period_all),

                ExpensePeriodHelper.PERIOD_ALL, false));

    }



    @Override

    public void onResume() {

        super.onResume();

        loadStats();

    }



    private boolean isViewReady() {

        return isAdded() && getView() != null;

    }



    public void loadStats() {

        loadStats(false);

    }



    private void loadStats(boolean forceNetwork) {

        if (!isViewReady()) {

            return;

        }

        List<NoteItem> offline = NoteRepository.loadOffline(requireContext());

        if (!offline.isEmpty()) {

            if (!NoteRepository.isSameData(allNotes, offline)) {

                allNotes = offline;

                bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));

            } else if (allNotes.isEmpty()) {

                allNotes = offline;

                bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));

            }

            progressRecords.setVisibility(View.GONE);

        } else {

            progressRecords.setVisibility(View.VISIBLE);

        }

        errorLayout.setVisibility(View.GONE);

        txtEmpty.setVisibility(View.GONE);

        if (!forceNetwork && NoteRepository.isFresh(30_000) && !offline.isEmpty()) {

            return;

        }



        ApiHelper.withToken(
                () -> TransactionRepositoryImpl.getInstance().syncAndFetch(requireContext(),
                        new TransactionRepository.FetchCallback() {
                            @Override
                            public void onSuccess(List<NoteItem> incoming) {
                                if (!isViewReady()) {
                                    return;
                                }
                                progressRecords.setVisibility(View.GONE);
                                if (TransactionRepositoryImpl.getInstance().isSameData(allNotes, incoming)) {
                                    return;
                                }
                                allNotes = incoming;
                                TransactionRepositoryImpl.getInstance()
                                        .cacheFromApi(requireContext(), allNotes);
                                bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));
                            }

                            @Override
                            public void onError(String message) {
                                if (!isViewReady()) {
                                    return;
                                }
                                progressRecords.setVisibility(View.GONE);
                                List<NoteItem> cached = TransactionRepositoryImpl.getInstance()
                                        .loadOffline(requireContext());
                                if (!cached.isEmpty()) {
                                    allNotes = cached;
                                    bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));
                                } else {
                                    showError(message);
                                }
                            }
                        }),

                msg -> {
                    if (!isViewReady()) {
                        return;
                    }
                    progressRecords.setVisibility(View.GONE);
                    List<NoteItem> cached = TransactionRepositoryImpl.getInstance()
                            .loadOffline(requireContext());
                    if (!cached.isEmpty()) {
                        allNotes = cached;
                        bindStats(ExpensePeriodHelper.filterByPeriod(allNotes, selectedPeriod));
                    } else {
                        showError(msg);
                    }
                });

    }



    private void bindStats(List<NoteItem> notes) {

        if (!isViewReady()) {

            return;

        }

        double total = 0;

        Map<String, Double> byCategory = new LinkedHashMap<>();



        for (String cat : ExpenseCategories.all()) {

            byCategory.put(cat, 0.0);

        }



        for (NoteItem note : notes) {

            double amount = note.getAmount() != null ? note.getAmount() : 0;

            if (TransactionType.isIncome(note.getType())) continue;

            double displayAmount = CurrencyHelper.toDisplayAmount(

                    amount, note.getCurrency(), requireContext());

            total += displayAmount;

            String cat = ExpenseCategories.normalize(note.getTitle());

            byCategory.put(cat, byCategory.getOrDefault(cat, 0.0) + displayAmount);

        }



        bindMonthCompare();

        bindLineChart();



        Map<String, Double> chartData = new LinkedHashMap<>();

        for (Map.Entry<String, Double> e : byCategory.entrySet()) {

            if (e.getValue() > 0) {

                chartData.put(e.getKey(), e.getValue());

            }

        }



        txtTotalAmount.setText(CurrencyHelper.formatDisplay(requireContext(), total));

        txtTransactionCount.setText(notes.size() + " giao dịch");



        if (chartData.isEmpty()) {

            txtEmpty.setVisibility(View.VISIBLE);

            cardPieChart.setVisibility(View.GONE);

            cardBarChart.setVisibility(View.GONE);

            adapter.setItems(new ArrayList<>());

            return;

        }



        txtEmpty.setVisibility(View.GONE);

        cardPieChart.setVisibility(View.VISIBLE);

        cardBarChart.setVisibility(View.VISIBLE);

        ChartHelper.setupPieChart(pieChart, requireContext(), chartData);

        ChartHelper.setupBarChart(barChart, requireContext(), chartData);



        List<CategoryStatAdapter.CategoryStat> stats = new ArrayList<>();

        for (Map.Entry<String, Double> e : chartData.entrySet()) {

            float progress = total > 0 ? (float) (e.getValue() / total) : 0f;

            stats.add(new CategoryStatAdapter.CategoryStat(e.getKey(), e.getValue(), progress));

        }

        stats.sort((a, b) -> Double.compare(b.amount, a.amount));

        adapter.setItems(stats);

    }



    private void bindMonthCompare() {

        if (txtMonthCompare == null) return;

        double thisMonth = ExpensePeriodHelper.sumExpenses(requireContext(),

                ExpensePeriodHelper.currentMonth(allNotes));

        double lastMonth = ExpensePeriodHelper.sumExpenses(requireContext(),

                ExpensePeriodHelper.previousMonth(allNotes));

        if (lastMonth <= 0) {

            txtMonthCompare.setVisibility(View.GONE);

            return;

        }

        double pct = ((thisMonth - lastMonth) / lastMonth) * 100;

        String sign = pct >= 0 ? "+" : "";

        txtMonthCompare.setVisibility(View.VISIBLE);

        txtMonthCompare.setText(getString(R.string.month_compare_format,

                sign + String.format(java.util.Locale.getDefault(), "%.0f%% chi tiêu", pct)));

    }



    private void bindLineChart() {

        if (lineChart == null || cardLineChart == null) return;

        List<ExpensePeriodHelper.MonthExpense> months =

                ExpensePeriodHelper.lastMonthsExpense(requireContext(), allNotes, 6);

        ChartHelper.setupLineChart(lineChart, requireContext(), months);

        cardLineChart.setVisibility(View.VISIBLE);

    }



    private void showError(String msg) {

        if (!isViewReady()) {

            return;

        }

        errorLayout.setVisibility(View.VISIBLE);

        TextView txt = errorLayout.findViewById(R.id.txtErrorMessage);

        if (txt != null) txt.setText(msg);

    }

}


