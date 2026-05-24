package com.example.moni;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CategoryPickerAdapter extends RecyclerView.Adapter<CategoryPickerAdapter.ViewHolder> {

    public interface OnCategorySelectedListener {
        void onCategorySelected(String category);
    }

    private final List<String> categories = new ArrayList<>();
    private final OnCategorySelectedListener listener;
    private int selectedIndex = 0;

    public CategoryPickerAdapter(OnCategorySelectedListener listener) {
        this.listener = listener;
        categories.addAll(ExpenseCategories.all());
    }

    public void setSelectedCategory(String category) {
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).equals(category)) {
                selectedIndex = i;
                notifyDataSetChanged();
                return;
            }
        }
    }

    public String getSelectedCategory() {
        return categories.get(selectedIndex);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_picker, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String category = categories.get(position);
        holder.txtCategory.setText(category);
        int color = ExpenseCategories.colorFor(holder.itemView.getContext(), category);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        holder.viewIconBg.setBackground(circle);
        holder.imgCategory.setImageResource(ExpenseCategories.iconFor(category));
        holder.imgCategory.setColorFilter(0xFFFFFFFF);

        boolean selected = position == selectedIndex;
        holder.itemView.setAlpha(selected ? 1f : 0.65f);
        holder.itemView.setScaleX(selected ? 1.05f : 1f);
        holder.itemView.setScaleY(selected ? 1.05f : 1f);
        holder.viewIconBg.setForeground(selected
                ? ContextCompat.getDrawable(holder.itemView.getContext(), R.drawable.bg_category_selected_ring)
                : null);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }
            int old = selectedIndex;
            selectedIndex = pos;
            notifyItemChanged(old);
            notifyItemChanged(selectedIndex);
            listener.onCategorySelected(categories.get(selectedIndex));
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        FrameLayout viewIconBg;
        ImageView imgCategory;
        TextView txtCategory;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            viewIconBg = itemView.findViewById(R.id.viewIconBg);
            imgCategory = itemView.findViewById(R.id.imgCategory);
            txtCategory = itemView.findViewById(R.id.txtCategory);
        }
    }
}
