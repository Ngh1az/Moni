package com.example.moni;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class ExpenseDetailActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";
    public static final String EXTRA_DELETED_NOTE_ID = "deleted_note_id";

    private String noteId;
    private ProgressBar progressDetail;
    private View cardDetail;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadDetail();
                            setResult(RESULT_OK);
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_detail);

        noteId = getIntent().getStringExtra(EXTRA_NOTE_ID);
        if (noteId == null) {
            finish();
            return;
        }

        progressDetail = findViewById(R.id.progressDetail);
        cardDetail = findViewById(R.id.cardDetail);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent intent = new Intent(this, ExpenseFormActivity.class);
            intent.putExtra(ExpenseFormActivity.EXTRA_NOTE_ID, noteId);
            editLauncher.launch(intent);
        });
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());

        loadDetail();
    }

    private void loadDetail() {
        progressDetail.setVisibility(View.VISIBLE);
        cardDetail.setVisibility(View.GONE);

        NoteItem local = TransactionRepositoryImpl.getInstance().getById(this, noteId);
        if (local != null) {
            bindDetail(local);
            cardDetail.setVisibility(View.VISIBLE);
            progressDetail.setVisibility(View.GONE);
            return;
        }

        progressDetail.setVisibility(View.GONE);
        Toast.makeText(this, "Không tìm thấy giao dịch", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void bindDetail(NoteItem note) {
        ((TextView) findViewById(R.id.txtDetailCategory)).setText(note.getTitle());
        double amount = note.getAmount() != null ? note.getAmount() : 0;
        TextView txtAmount = findViewById(R.id.txtDetailAmount);
        txtAmount.setText(CurrencyHelper.format(this, amount, note.getCurrency()));
        if (TransactionType.isIncome(note.getType())) {
            txtAmount.setTextColor(getColor(R.color.success));
        } else {
            txtAmount.setTextColor(getColor(R.color.white));
        }
        TextView txtType = findViewById(R.id.txtDetailType);
        if (txtType != null) {
            String typeLabel = TransactionType.isIncome(note.getType())
                    ? getString(R.string.type_income) : getString(R.string.type_expense);
            txtType.setText(getString(R.string.type_label_format, typeLabel));
        }
        ((TextView) findViewById(R.id.txtDetailNote)).setText(note.getContent());
        String date = note.getCreatedAt() != null ? note.getCreatedAt() : "";
        ((TextView) findViewById(R.id.txtDetailDate)).setText("Tạo lúc: " + date);
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Xoá chi tiêu")
                .setMessage("Bạn có chắc muốn xoá mục này?")
                .setPositiveButton("Xoá", (d, w) -> deleteNote())
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void deleteNote() {
        progressDetail.setVisibility(View.VISIBLE);
        TransactionRepositoryImpl.getInstance().delete(this, noteId,
                new TransactionRepository.VoidCallback() {
                    @Override
                    public void onSuccess() {
                        progressDetail.setVisibility(View.GONE);
                        AnimationHelper.removeView(cardDetail, () -> {
                            Intent data = new Intent();
                            data.putExtra(EXTRA_DELETED_NOTE_ID, noteId);
                            setResult(RESULT_OK, data);
                            finish();
                            overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                        });
                    }

                    @Override
                    public void onError(String message) {
                        progressDetail.setVisibility(View.GONE);
                        Toast.makeText(ExpenseDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
