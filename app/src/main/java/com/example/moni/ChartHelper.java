package com.example.moni;

import android.content.Context;
import android.graphics.Color;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ChartHelper {

    private ChartHelper() {}

    public static void setupPieChart(PieChart chart, Context context, Map<String, Double> byCategory) {
        chart.getDescription().setEnabled(false);
        chart.setUsePercentValues(true);
        chart.setDrawHoleEnabled(true);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setTransparentCircleAlpha(0);
        chart.setEntryLabelColor(context.getColor(R.color.text_main));
        chart.setEntryLabelTextSize(11f);
        chart.getLegend().setEnabled(true);
        chart.getLegend().setTextColor(context.getColor(R.color.text_secondary));

        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> e : byCategory.entrySet()) {
            if (e.getValue() > 0) {
                entries.add(new PieEntry(e.getValue().floatValue(), e.getKey()));
            }
        }

        if (entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText(context.getString(R.string.chart_no_data));
            chart.setNoDataTextColor(context.getColor(R.color.text_secondary));
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setSliceSpace(2f);
        dataSet.setColors(colorsForCategories(context, byCategory.keySet().toArray(new String[0])));
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(Color.WHITE);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter());
        chart.setData(data);
        chart.animateY(800);
        chart.invalidate();
    }

    public static void setupBarChart(BarChart chart, Context context, Map<String, Double> byCategory) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        chart.setFitBars(true);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(context.getColor(R.color.text_secondary));
        xAxis.setDrawGridLines(false);

        chart.getAxisLeft().setTextColor(context.getColor(R.color.text_secondary));
        chart.getAxisRight().setEnabled(false);

        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Double> e : byCategory.entrySet()) {
            if (e.getValue() > 0) {
                entries.add(new BarEntry(i, e.getValue().floatValue()));
                labels.add(shortLabel(e.getKey()));
                i++;
            }
        }

        if (entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText(context.getString(R.string.chart_no_data));
            chart.setNoDataTextColor(context.getColor(R.color.text_secondary));
            return;
        }

        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColors(colorsForCategories(context, labels.toArray(new String[0])));
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(context.getColor(R.color.text_main));

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        chart.setData(barData);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        chart.animateY(800);
        chart.invalidate();
    }

    private static String shortLabel(String name) {
        if (name.length() <= 8) return name;
        return name.substring(0, 7) + "…";
    }

    public static void setupLineChart(LineChart chart, Context context,
                                      List<ExpensePeriodHelper.MonthExpense> months) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getAxisRight().setEnabled(false);
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getXAxis().setDrawGridLines(false);
        chart.getXAxis().setTextColor(context.getColor(R.color.text_secondary));
        chart.getAxisLeft().setTextColor(context.getColor(R.color.text_secondary));
        chart.getAxisLeft().setAxisMinimum(0f);

        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < months.size(); i++) {
            entries.add(new Entry(i, (float) months.get(i).amount));
            labels.add(months.get(i).label);
        }
        if (entries.isEmpty()) {
            chart.clear();
            chart.setNoDataText(context.getString(R.string.chart_no_data));
            return;
        }
        LineDataSet set = new LineDataSet(entries, "");
        set.setColor(context.getColor(R.color.primary));
        set.setCircleColor(context.getColor(R.color.primary));
        set.setLineWidth(2f);
        set.setCircleRadius(4f);
        set.setDrawValues(false);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        chart.setData(new LineData(set));
        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        chart.animateX(600);
        chart.invalidate();
    }

    private static List<Integer> colorsForCategories(Context context, String[] categories) {
        List<Integer> colors = new ArrayList<>();
        for (String cat : categories) {
            colors.add(ExpenseCategories.colorFor(context, cat));
        }
        if (colors.isEmpty()) {
            colors.add(context.getColor(R.color.primary));
        }
        return colors;
    }
}
