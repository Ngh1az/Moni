package com.example.moni;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.ChipGroup;

public class QuickAddBottomSheet extends BottomSheetDialogFragment {

    public interface SavedListener {
        void onSaved();
    }

    private SavedListener listener;
    private AmountInputFormatter amountFormatter;
    private CategoryPickerAdapter categoryAdapter;
    private String selectedCurrency = CurrencyHelper.VND;
    private String selectedType = TransactionType.EXPENSE;

    public void setSavedListener(SavedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.layout_bottom_sheet_expense, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        EditText edtAmount = view.findViewById(R.id.edtAmount);
        EditText edtNote = view.findViewById(R.id.edtNote);
        ChipGroup chipGroupCurrency = view.findViewById(R.id.chipGroupCurrency);
        ChipGroup chipGroupType = view.findViewById(R.id.chipGroupType);
        RecyclerView recyclerCategories = view.findViewById(R.id.recyclerCategories);

        selectedCurrency = CurrencyPrefs.getDisplayCurrency(requireContext());
        amountFormatter = new AmountInputFormatter(edtAmount);
        amountFormatter.setCurrency(selectedCurrency);

        categoryAdapter = new CategoryPickerAdapter(category -> { });
        recyclerCategories.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        recyclerCategories.setAdapter(categoryAdapter);

        if (chipGroupCurrency != null) {
            chipGroupCurrency.addView(FilterChipHelper.createChip(
                    requireContext(), CurrencyHelper.VND, CurrencyHelper.VND,
                    CurrencyHelper.VND.equals(selectedCurrency)));
            chipGroupCurrency.addView(FilterChipHelper.createChip(
                    requireContext(), CurrencyHelper.USD, CurrencyHelper.USD,
                    CurrencyHelper.USD.equals(selectedCurrency)));
            FilterChipHelper.bindSingleChoice(chipGroupCurrency, tag -> {
                selectedCurrency = CurrencyHelper.normalize(tag);
                amountFormatter.setCurrency(selectedCurrency);
            });
        }

        if (chipGroupType != null) {
            chipGroupType.addView(FilterChipHelper.createChip(
                    requireContext(), getString(R.string.type_expense), TransactionType.EXPENSE, true));
            chipGroupType.addView(FilterChipHelper.createChip(
                    requireContext(), getString(R.string.type_income), TransactionType.INCOME, false));
            FilterChipHelper.bindSingleChoice(chipGroupType, tag -> selectedType = tag);
        }

        view.findViewById(R.id.btnSaveExpense).setOnClickListener(v -> {
            String amountStr = edtAmount.getText().toString().trim();
            String note = edtNote.getText().toString().trim();
            if (amountStr.isEmpty()) {
                Toast.makeText(requireContext(), R.string.amount_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            String category = categoryAdapter.getSelectedCategory();
            if (category == null || category.isEmpty()) {
                Toast.makeText(requireContext(), R.string.select_category_hint, Toast.LENGTH_SHORT).show();
                return;
            }
            double amount;
            try {
                amount = CurrencyHelper.parseAmount(amountStr, selectedCurrency);
                if (amount <= 0) {
                    Toast.makeText(requireContext(), R.string.amount_invalid, Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), R.string.amount_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            String content = note.isEmpty()
                    ? (TransactionType.isIncome(selectedType) ? "Thu " : "Chi tiêu ") + category
                    : note;
            NoteRequest request = new NoteRequest(category, content, amount, selectedCurrency, selectedType, null, null);
            TransactionRepositoryImpl.getInstance().create(requireContext(), request,
                    new TransactionRepository.ItemCallback() {
                        @Override
                        public void onSuccess(NoteItem item) {
                            if (listener != null) {
                                listener.onSaved();
                            }
                            dismiss();
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}
