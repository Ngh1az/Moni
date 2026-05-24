package com.example.moni;



import android.view.LayoutInflater;

import android.view.View;

import android.view.ViewGroup;

import android.widget.TextView;



import androidx.annotation.NonNull;

import androidx.recyclerview.widget.RecyclerView;



import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;

import java.util.List;



public class CategoryStatAdapter extends RecyclerView.Adapter<CategoryStatAdapter.ViewHolder> {



    public static class CategoryStat {

        public final String name;

        public final double amount;

        public final float progress;



        public CategoryStat(String name, double amount, float progress) {

            this.name = name;

            this.amount = amount;

            this.progress = progress;

        }

    }



    private final List<CategoryStat> items = new ArrayList<>();



    public void setItems(List<CategoryStat> stats) {

        items.clear();

        items.addAll(stats);

        notifyDataSetChanged();

    }



    @NonNull

    @Override

    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View v = LayoutInflater.from(parent.getContext())

                .inflate(R.layout.item_category_stat, parent, false);

        return new ViewHolder(v);

    }



    @Override

    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        CategoryStat stat = items.get(position);

        holder.txtName.setText(stat.name);

        holder.txtAmount.setText(CurrencyHelper.formatDisplay(holder.itemView.getContext(), stat.amount));

        holder.progress.setProgress((int) (stat.progress * 100));

        int color = ExpenseCategories.colorFor(holder.itemView.getContext(), stat.name);

        holder.progress.setIndicatorColor(color);

    }



    @Override

    public int getItemCount() {

        return items.size();

    }



    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView txtName;

        TextView txtAmount;

        LinearProgressIndicator progress;



        ViewHolder(@NonNull View itemView) {

            super(itemView);

            txtName = itemView.findViewById(R.id.txtCategoryName);

            txtAmount = itemView.findViewById(R.id.txtCategoryAmount);

            progress = itemView.findViewById(R.id.progressCategory);

        }

    }

}


