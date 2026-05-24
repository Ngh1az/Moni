package com.example.moni;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

public final class AmountInputFormatter implements TextWatcher {

    private final EditText editText;
    private String currency = CurrencyHelper.VND;
    private boolean selfChange;

    public AmountInputFormatter(EditText editText) {
        this.editText = editText;
        editText.addTextChangedListener(this);
    }

    public void setCurrency(String currency) {
        this.currency = CurrencyHelper.normalize(currency);
        applyInputMode();
    }

    public void setAmount(double amount) {
        selfChange = true;
        if (amount <= 0) {
            editText.setText("");
        } else if (CurrencyHelper.USD.equals(currency)) {
            editText.setText(trimTrailingZeros(amount));
        } else {
            editText.setText(CurrencyHelper.formatVndAmount(amount));
        }
        editText.setSelection(editText.getText().length());
        selfChange = false;
    }

    public void clear() {
        selfChange = true;
        editText.setText("");
        selfChange = false;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (selfChange) {
            return;
        }
        if (CurrencyHelper.USD.equals(currency)) {
            return;
        }

        String digits = CurrencyHelper.sanitizeVndDigits(s.toString());
        if (digits.isEmpty()) {
            if (s.length() > 0) {
                selfChange = true;
                s.clear();
                selfChange = false;
            }
            return;
        }

        String formatted = CurrencyHelper.formatVndInput(digits);
        if (formatted.contentEquals(s)) {
            return;
        }

        selfChange = true;
        editText.setText(formatted);
        editText.setSelection(formatted.length());
        selfChange = false;
    }

    private void applyInputMode() {
        if (CurrencyHelper.USD.equals(currency)) {
            editText.setInputType(android.text.InputType.TYPE_CLASS_NUMBER
                    | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            editText.setHint("0.00");
        } else {
            editText.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            editText.setHint("0");
        }
    }

    private static String trimTrailingZeros(double amount) {
        if (!Double.isFinite(amount) || amount > CurrencyHelper.MAX_USD_AMOUNT) {
            return String.valueOf((long) CurrencyHelper.MAX_USD_AMOUNT);
        }
        if (amount == (long) amount) {
            return String.valueOf((long) amount);
        }
        return String.valueOf(amount);
    }
}
