package com.example.moni;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;

public final class HomeSummaryBinder {

    private HomeSummaryBinder() {}

    public static void bind(Context context,
                            HomeUiState.SummaryState summary,
                            TextView txtMonthTotal,
                            TextView txtMonthCount,
                            TextView txtSummaryLabel,
                            LinearProgressIndicator progressBudget,
                            TextView txtBudgetHint) {
        if (summary == null) {
            return;
        }
        txtMonthTotal.setText(summary.monthTotal);
        txtMonthCount.setText(summary.monthCount);
        txtSummaryLabel.setText(summary.summaryLabel);

        if (summary.showBudget) {
            progressBudget.setVisibility(View.VISIBLE);
            txtBudgetHint.setVisibility(View.VISIBLE);
            AnimationHelper.animateProgress(progressBudget, summary.budgetProgress);
            progressBudget.setIndicatorColor(ContextCompat.getColor(
                    context, summary.budgetIndicatorColorRes));
            txtBudgetHint.setText(summary.budgetHint);
            txtBudgetHint.setTextColor(ContextCompat.getColor(context, summary.budgetHintColorRes));
        } else {
            progressBudget.setVisibility(View.GONE);
            txtBudgetHint.setVisibility(View.GONE);
        }

    }
}
