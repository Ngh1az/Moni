package com.example.moni;



import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import android.widget.EditText;

import android.widget.ProgressBar;

import android.widget.TextView;

import android.widget.Toast;



import androidx.appcompat.app.AppCompatActivity;

import androidx.recyclerview.widget.GridLayoutManager;

import androidx.recyclerview.widget.RecyclerView;



import com.google.android.material.chip.Chip;

import com.google.android.material.chip.ChipGroup;



import java.util.ArrayList;

import retrofit2.Call;

import retrofit2.Callback;

import retrofit2.Response;



public class ExpenseFormActivity extends AppCompatActivity {



    public static final String EXTRA_NOTE_ID = "note_id";



    private EditText edtAmount;

    private CategoryPickerAdapter categoryAdapter;

    private EditText edtNote;

    private ProgressBar progressForm;

    private ChipGroup chipGroupCurrency;
    private ChipGroup chipGroupType;

    private String editNoteId;

    private String selectedCurrency = CurrencyHelper.VND;
    private String selectedType = TransactionType.EXPENSE;

    private AmountInputFormatter amountFormatter;



    @Override

    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_expense_form);



        edtAmount = findViewById(R.id.edtAmount);

        amountFormatter = new AmountInputFormatter(edtAmount);

        edtNote = findViewById(R.id.edtNote);

        progressForm = findViewById(R.id.progressForm);

        chipGroupCurrency = findViewById(R.id.chipGroupCurrency);
        chipGroupType = findViewById(R.id.chipGroupType);

        TextView txtFormTitle = findViewById(R.id.txtFormTitle);

        RecyclerView recyclerCategories = findViewById(R.id.recyclerCategories);



        selectedCurrency = CurrencyPrefs.getDisplayCurrency(this);

        setupCurrencyChips();
        setupTypeChips();



        categoryAdapter = new CategoryPickerAdapter(category -> { });

        recyclerCategories.setLayoutManager(new GridLayoutManager(this, 4));

        recyclerCategories.setAdapter(categoryAdapter);



        editNoteId = getIntent().getStringExtra(EXTRA_NOTE_ID);

        boolean isEdit = editNoteId != null;

        txtFormTitle.setText(isEdit ? R.string.edit_expense_title : R.string.add_expense_title);



        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnSave).setOnClickListener(v -> save(isEdit));



        if (isEdit) {

            loadForEdit();

        }

    }



    private void setupCurrencyChips() {

        chipGroupCurrency.removeAllViews();

        chipGroupCurrency.addView(FilterChipHelper.createChip(

                this, CurrencyHelper.VND, CurrencyHelper.VND,

                CurrencyHelper.VND.equals(selectedCurrency)));

        chipGroupCurrency.addView(FilterChipHelper.createChip(

                this, CurrencyHelper.USD, CurrencyHelper.USD,

                CurrencyHelper.USD.equals(selectedCurrency)));

        FilterChipHelper.bindSingleChoice(chipGroupCurrency, tag -> {

            String previous = selectedCurrency;

            selectedCurrency = CurrencyHelper.normalize(tag);

            reformatAmountForCurrency(previous);

            amountFormatter.setCurrency(selectedCurrency);

        });

        amountFormatter.setCurrency(selectedCurrency);

    }

    private void setupTypeChips() {
        if (chipGroupType == null) return;
        chipGroupType.removeAllViews();
        chipGroupType.addView(FilterChipHelper.createChip(
                this, getString(R.string.type_expense), TransactionType.EXPENSE,
                TransactionType.EXPENSE.equals(selectedType)));
        chipGroupType.addView(FilterChipHelper.createChip(
                this, getString(R.string.type_income), TransactionType.INCOME,
                TransactionType.INCOME.equals(selectedType)));
        FilterChipHelper.bindSingleChoice(chipGroupType, tag -> selectedType = tag);
    }



    private void reformatAmountForCurrency(String previousCurrency) {

        String text = edtAmount.getText().toString().trim();

        if (text.isEmpty()) {

            return;

        }

        try {

            double amount = CurrencyHelper.parseAmount(text, previousCurrency);

            amountFormatter.setAmount(amount);

        } catch (NumberFormatException ignored) {

            amountFormatter.clear();

        }

    }



    private void selectCategory(String category) {

        categoryAdapter.setSelectedCategory(ExpenseCategories.normalize(category));

    }



    private String getSelectedCategory() {

        return categoryAdapter.getSelectedCategory();

    }



    private void selectCurrency(String currency) {

        selectedCurrency = CurrencyHelper.normalize(currency);

        for (int i = 0; i < chipGroupCurrency.getChildCount(); i++) {

            View child = chipGroupCurrency.getChildAt(i);

            if (child instanceof Chip) {

                Chip chip = (Chip) child;

                chip.setChecked(selectedCurrency.equals(chip.getTag()));

            }

        }

        amountFormatter.setCurrency(selectedCurrency);

    }



    private void loadForEdit() {
        NoteItem local = TransactionRepositoryImpl.getInstance().getById(this, editNoteId);
        if (local != null) {
            bindEditForm(local);
            return;
        }
        progressForm.setVisibility(View.GONE);
        Toast.makeText(this, "Không tải dữ liệu", Toast.LENGTH_SHORT).show();
    }

    private void bindEditForm(NoteItem n) {
        selectCurrency(n.getCurrency());
        selectedType = TransactionType.normalize(n.getType());
        setupTypeChips();
        if (n.getAmount() != null) {
            amountFormatter.setAmount(n.getAmount());
        }
        selectCategory(n.getTitle());
        edtNote.setText(n.getContent());
    }



    private void save(boolean isEdit) {

        String amountStr = edtAmount.getText().toString().trim();

        String category = getSelectedCategory();

        String note = edtNote.getText().toString().trim();

        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập số tiền", Toast.LENGTH_SHORT).show();
            return;
        }

        if (category == null || category.isEmpty()) {
            Toast.makeText(this, R.string.select_category_hint, Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = CurrencyHelper.parseAmount(amountStr, selectedCurrency);
            if (amount <= 0) {
                Toast.makeText(this, "Số tiền phải lớn hơn 0", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (NumberFormatException e) {
            int msg = "too large".equals(e.getMessage())
                    ? R.string.amount_too_large
                    : R.string.amount_invalid;
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            return;
        }

        String content = note.isEmpty()
                ? (TransactionType.isIncome(selectedType) ? "Thu " : "Chi tiêu ") + category
                : note;

        NoteRequest request = new NoteRequest(category, content, amount, selectedCurrency,
                selectedType, null, null);



        progressForm.setVisibility(View.VISIBLE);

        TransactionRepository repository = TransactionRepositoryImpl.getInstance();
        TransactionRepository.ItemCallback callback = new TransactionRepository.ItemCallback() {
            @Override
            public void onSuccess(NoteItem item) {
                progressForm.setVisibility(View.GONE);
                Toast.makeText(ExpenseFormActivity.this,
                        isEdit ? R.string.expense_updated_success : R.string.expense_saved_success,
                        Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onError(String message) {
                progressForm.setVisibility(View.GONE);
                Toast.makeText(ExpenseFormActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        };

        if (isEdit) {
            repository.update(this, editNoteId, request, callback);
        } else {
            repository.create(this, request, callback);
        }
    }
}


