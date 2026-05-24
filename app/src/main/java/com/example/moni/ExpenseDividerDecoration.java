package com.example.moni;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

public class ExpenseDividerDecoration extends RecyclerView.ItemDecoration {

    private final Drawable divider;
    private final int leftPadding;

    public ExpenseDividerDecoration(@NonNull Context context) {
        divider = ContextCompat.getDrawable(context, R.drawable.divider_expense);
        leftPadding = (int) (72 * context.getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDrawOver(@NonNull Canvas canvas, @NonNull RecyclerView parent,
                           @NonNull RecyclerView.State state) {
        int childCount = parent.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            int position = parent.getChildAdapterPosition(child);
            if (position == RecyclerView.NO_POSITION) {
                continue;
            }
            RecyclerView.Adapter<?> adapter = parent.getAdapter();
            if (adapter == null || adapter.getItemViewType(position) != ExpenseListAdapter.TYPE_ITEM) {
                continue;
            }
            if (position + 1 < adapter.getItemCount()
                    && adapter.getItemViewType(position + 1) == ExpenseListAdapter.TYPE_ITEM) {
                int left = parent.getPaddingLeft() + leftPadding;
                int right = parent.getWidth() - parent.getPaddingRight();
                int top = child.getBottom();
                int bottom = top + (divider != null ? divider.getIntrinsicHeight() : 1);
                if (divider != null) {
                    divider.setBounds(left, top, right, bottom);
                    divider.draw(canvas);
                }
            }
        }
    }
}
