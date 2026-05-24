package com.example.moni;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import android.util.LruCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ExpenseListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ITEM = 1;

    public interface OnItemClickListener {
        void onItemClick(NoteItem item);
    }

    public static final class Row {
        final int type;
        final String header;
        final NoteItem item;

        private Row(int type, String header, NoteItem item) {
            this.type = type;
            this.header = header;
            this.item = item;
        }

        static Row header(String label) {
            return new Row(TYPE_HEADER, label, null);
        }

        static Row item(NoteItem note) {
            return new Row(TYPE_ITEM, null, note);
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnItemClickListener listener;
    private final LruCache<Integer, GradientDrawable> iconBgCache = new LruCache<>(16);
    private boolean animateItems;

    public ExpenseListAdapter(OnItemClickListener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void setRows(List<Row> newRows) {
        setRows(newRows, false);
    }

    public void setRows(List<Row> newRows, boolean animate) {
        List<Row> oldRows = new ArrayList<>(rows);
        rows.clear();
        if (newRows != null) {
            rows.addAll(newRows);
        }
        animateItems = animate;
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new RowDiffCallback(oldRows, rows));
        diffResult.dispatchUpdatesTo(this);
    }

    @Override
    public long getItemId(int position) {
        Row row = rows.get(position);
        if (row.type == TYPE_HEADER) {
            return row.header != null ? row.header.hashCode() & 0xFFFFFFFFL : position;
        }
        return row.item != null && row.item.getId() != null
                ? row.item.getId().hashCode() & 0xFFFFFFFFL
                : position;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderViewHolder(inflater.inflate(R.layout.item_expense_header, parent, false));
        }
        ItemViewHolder itemHolder = new ItemViewHolder(inflater.inflate(R.layout.item_expense, parent, false));
        itemHolder.itemView.setOnClickListener(v -> {
            int position = itemHolder.getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION) {
                return;
            }
            Row row = rows.get(position);
            if (row.item != null) {
                listener.onItemClick(row.item);
            }
        });
        return itemHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).txtHeader.setText(row.header);
            return;
        }

        ItemViewHolder itemHolder = (ItemViewHolder) holder;
        NoteItem note = row.item;
        String category = ExpenseCategories.normalize(note.getTitle());
        itemHolder.txtCategory.setText(category);
        itemHolder.txtNote.setText(note.getContent() != null ? note.getContent() : "");
        double amount = note.getAmount() != null ? note.getAmount() : 0;
        boolean income = TransactionType.isIncome(note.getType());
        if (income) {
            itemHolder.txtAmount.setText("+" + CurrencyHelper.format(
                    itemHolder.itemView.getContext(), amount, note.getCurrency()));
            itemHolder.txtAmount.setTextColor(ContextCompat.getColor(
                    itemHolder.itemView.getContext(), R.color.amount_positive));
        } else {
            itemHolder.txtAmount.setText(CurrencyHelper.formatExpense(
                    itemHolder.itemView.getContext(), amount, note.getCurrency()));
            itemHolder.txtAmount.setTextColor(ContextCompat.getColor(
                    itemHolder.itemView.getContext(), R.color.expense_amount));
        }

        int color = ExpenseCategories.colorFor(itemHolder.itemView.getContext(), category);
        itemHolder.viewIconBg.setBackground(getCircleDrawable(color));
        itemHolder.imgCategory.setImageResource(ExpenseCategories.iconFor(category));
        itemHolder.imgCategory.setColorFilter(0xFFFFFFFF);

        if (animateItems) {
            AnimationHelper.revealItem(itemHolder.itemView, position);
            if (position >= rows.size() - 1) {
                animateItems = false;
            }
        }
    }

    private GradientDrawable getCircleDrawable(int color) {
        GradientDrawable cached = iconBgCache.get(color);
        if (cached != null) {
            return cached;
        }
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        iconBgCache.put(color, circle);
        return circle;
    }

    public boolean removeNoteById(String noteId) {
        if (noteId == null) {
            return false;
        }
        int removeIndex = -1;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            if (row.type == TYPE_ITEM && noteId.equals(row.item.getId())) {
                removeIndex = i;
                break;
            }
        }
        if (removeIndex < 0) {
            return false;
        }

        rows.remove(removeIndex);
        notifyItemRemoved(removeIndex);

        int headerIndex = -1;
        for (int i = removeIndex - 1; i >= 0; i--) {
            if (rows.get(i).type == TYPE_HEADER) {
                headerIndex = i;
                break;
            }
        }
        if (headerIndex >= 0) {
            boolean hasItems = false;
            for (int i = headerIndex + 1; i < rows.size(); i++) {
                if (rows.get(i).type == TYPE_HEADER) {
                    break;
                }
                if (rows.get(i).type == TYPE_ITEM) {
                    hasItems = true;
                    break;
                }
            }
            if (!hasItems) {
                rows.remove(headerIndex);
                notifyItemRemoved(headerIndex);
            }
        }
        return true;
    }

    public int countVisibleItems() {
        int count = 0;
        for (Row row : rows) {
            if (row.type == TYPE_ITEM) {
                count++;
            }
        }
        return count;
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private static final class RowDiffCallback extends DiffUtil.Callback {
        private final List<Row> oldRows;
        private final List<Row> newRows;

        RowDiffCallback(List<Row> oldRows, List<Row> newRows) {
            this.oldRows = oldRows;
            this.newRows = newRows;
        }

        @Override
        public int getOldListSize() {
            return oldRows.size();
        }

        @Override
        public int getNewListSize() {
            return newRows.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            Row oldRow = oldRows.get(oldItemPosition);
            Row newRow = newRows.get(newItemPosition);
            if (oldRow.type != newRow.type) {
                return false;
            }
            if (oldRow.type == TYPE_HEADER) {
                return Objects.equals(oldRow.header, newRow.header);
            }
            return Objects.equals(oldRow.item.getId(), newRow.item.getId());
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            Row oldRow = oldRows.get(oldItemPosition);
            Row newRow = newRows.get(newItemPosition);
            if (oldRow.type == TYPE_HEADER) {
                return Objects.equals(oldRow.header, newRow.header);
            }
            NoteItem a = oldRow.item;
            NoteItem b = newRow.item;
            return Objects.equals(a.getTitle(), b.getTitle())
                    && Objects.equals(a.getContent(), b.getContent())
                    && Objects.equals(a.getAmount(), b.getAmount())
                    && Objects.equals(a.getCurrency(), b.getCurrency())
                    && Objects.equals(a.getType(), b.getType());
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView txtHeader;

        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            txtHeader = itemView.findViewById(R.id.txtDateHeader);
        }
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        View viewIconBg;
        ImageView imgCategory;
        TextView txtCategory;
        TextView txtNote;
        TextView txtAmount;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            viewIconBg = itemView.findViewById(R.id.viewIconBg);
            imgCategory = itemView.findViewById(R.id.imgCategory);
            txtCategory = itemView.findViewById(R.id.txtCategory);
            txtNote = itemView.findViewById(R.id.txtNote);
            txtAmount = itemView.findViewById(R.id.txtAmount);
        }
    }
}
