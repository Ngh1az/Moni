package com.example.moni;



import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;

import android.view.LayoutInflater;

import android.view.View;

import android.view.ViewGroup;

import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import androidx.annotation.Nullable;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;



import com.google.android.gms.auth.api.signin.GoogleSignIn;

import com.google.android.gms.auth.api.signin.GoogleSignInClient;

import com.google.android.gms.auth.api.signin.GoogleSignInOptions;

import com.google.android.material.button.MaterialButton;

import com.google.android.material.switchmaterial.SwitchMaterial;

import com.google.android.material.textfield.TextInputEditText;

import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.EmailAuthProvider;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.google.firebase.auth.FirebaseAuth;

import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.auth.UserInfo;



public class SettingsFragment extends Fragment {

    private SwitchMaterial switchDark;


    @Nullable

    @Override

    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,

                             @Nullable Bundle savedInstanceState) {

        return inflater.inflate(R.layout.fragment_settings, container, false);

    }



    @Override

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);



        view.findViewById(R.id.rowProfile).setOnClickListener(v ->

                startActivity(new Intent(requireContext(), ProfileActivity.class)));



        view.findViewById(R.id.rowChangePassword).setOnClickListener(v -> showChangePasswordDialog());

        TextView txtBudgetValue = view.findViewById(R.id.txtBudgetValue);
        updateBudgetLabel(txtBudgetValue);
        view.findViewById(R.id.rowMonthlyBudget).setOnClickListener(v -> showBudgetDialog(txtBudgetValue));

        TextView txtCurrencyValue = view.findViewById(R.id.txtCurrencyValue);
        updateCurrencyLabel(txtCurrencyValue);
        view.findViewById(R.id.rowDisplayCurrency).setOnClickListener(v ->
                showCurrencyDialog(txtCurrencyValue));

        view.findViewById(R.id.rowUsdRate).setOnClickListener(v ->
                SettingsToolsHelper.showUsdRateDialog(this));
        view.findViewById(R.id.rowExportCsv).setOnClickListener(v -> exportNotes(true));
        view.findViewById(R.id.rowExportReport).setOnClickListener(v -> exportNotes(false));

        switchDark = view.findViewById(R.id.switchDarkMode);
        View rowDarkMode = view.findViewById(R.id.rowDarkMode);

        switchDark.setOnCheckedChangeListener(null);
        switchDark.setChecked(ThemeHelper.isDarkMode(requireContext()));
        rowDarkMode.setOnClickListener(v -> {
            boolean targetDark = !ThemeHelper.isDarkMode(requireContext());
            if (switchDark.isChecked() != targetDark) {
                switchDark.setChecked(targetDark);
            }
            ThemeHelper.setDarkMode(requireActivity(), targetDark);
        });



        SwitchMaterial switchNotif = view.findViewById(R.id.switchNotifications);

        switchNotif.setOnCheckedChangeListener((btn, checked) -> {

            if (checked) {

                FcmHelper.INSTANCE.registerToken(requireContext());

            }

        });



        MaterialButton btnLogout = view.findViewById(R.id.btnLogout);

        btnLogout.setOnClickListener(v -> logout());

    }

    @Override
    public void onResume() {
        super.onResume();
        if (switchDark != null) {
            switchDark.setChecked(ThemeHelper.isDarkMode(requireContext()));
        }
    }

    private void exportNotes(boolean csv) {
        ApiHelper.withToken(
                () -> TransactionRepositoryImpl.getInstance().syncAndFetch(requireContext(),
                        new TransactionRepository.FetchCallback() {
                            @Override
                            public void onSuccess(List<NoteItem> items) {
                                if (csv) SettingsToolsHelper.exportCsv(SettingsFragment.this, items);
                                else SettingsToolsHelper.exportReport(SettingsFragment.this, items);
                            }

                            @Override
                            public void onError(String message) {
                                List<NoteItem> offline = TransactionRepositoryImpl.getInstance()
                                        .loadOffline(requireContext());
                                if (!offline.isEmpty()) {
                                    if (csv) SettingsToolsHelper.exportCsv(SettingsFragment.this, offline);
                                    else SettingsToolsHelper.exportReport(SettingsFragment.this, offline);
                                } else {
                                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                                }
                            }
                        }),
                msg -> Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show());
    }

    private void updateBudgetLabel(TextView txtBudgetValue) {
        long budget = BudgetPrefs.getMonthlyBudget(requireContext());
        if (budget <= 0) {
            txtBudgetValue.setText(R.string.budget_not_set);
        } else {
            txtBudgetValue.setText(getString(
                    R.string.budget_per_month_format,
                    CurrencyHelper.formatDisplay(requireContext(), budget)));
        }
    }

    private void updateCurrencyLabel(TextView txtCurrencyValue) {
        String currency = CurrencyPrefs.getDisplayCurrency(requireContext());
        txtCurrencyValue.setText(CurrencyHelper.label(currency));
    }

    private void showCurrencyDialog(TextView txtCurrencyValue) {
        String current = CurrencyPrefs.getDisplayCurrency(requireContext());
        String[] options = {CurrencyHelper.VND, CurrencyHelper.USD};
        int checked = CurrencyHelper.USD.equals(current) ? 1 : 0;

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.display_currency)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    String selected = options[which];
                    if (!selected.equals(CurrencyPrefs.getDisplayCurrency(requireContext()))) {
                        CurrencyPrefs.setDisplayCurrency(requireContext(), selected);
                        BudgetAlertHelper.resetAlertForCurrentMonth(requireContext());
                        updateCurrencyLabel(txtCurrencyValue);
                        updateBudgetLabel(requireView().findViewById(R.id.txtBudgetValue));
                        requireActivity().recreate();
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBudgetDialog(TextView txtBudgetValue) {
        TextInputLayout til = new TextInputLayout(requireContext());
        til.setHint(getString(R.string.monthly_budget_hint,
                CurrencyHelper.label(CurrencyPrefs.getDisplayCurrency(requireContext()))));
        TextInputEditText edt = new TextInputEditText(requireContext());
        String displayCurrency = CurrencyPrefs.getDisplayCurrency(requireContext());
        AmountInputFormatter budgetFormatter = new AmountInputFormatter(edt);
        budgetFormatter.setCurrency(displayCurrency);
        long current = BudgetPrefs.getMonthlyBudget(requireContext());
        if (current > 0) {
            budgetFormatter.setAmount(current);
        }
        til.addView(edt);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad, pad, 0);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.monthly_budget)
                .setView(til)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String raw = textOf(edt).trim();
                    long amount = 0;
                    if (!raw.isEmpty()) {
                        try {
                            amount = Math.round(CurrencyHelper.parseAmount(raw, displayCurrency));
                        } catch (NumberFormatException e) {
                            int msg = "too large".equals(e.getMessage())
                                    ? R.string.amount_too_large
                                    : R.string.amount_invalid;
                            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    BudgetPrefs.setMonthlyBudget(requireContext(), amount);
                    updateBudgetLabel(txtBudgetValue);
                    Toast.makeText(requireContext(), R.string.budget_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }



    private void showChangePasswordDialog() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {

            Toast.makeText(requireContext(), R.string.auth_error_empty_email, Toast.LENGTH_SHORT).show();

            return;

        }

        if (!hasEmailPasswordProvider(user)) {

            Toast.makeText(requireContext(), R.string.change_password_google_only, Toast.LENGTH_LONG).show();

            return;

        }



        View dialogView = LayoutInflater.from(requireContext())

                .inflate(R.layout.dialog_change_password, null);

        TextInputLayout tilCurrent = dialogView.findViewById(R.id.tilCurrentPassword);

        TextInputLayout tilNew = dialogView.findViewById(R.id.tilNewPassword);

        TextInputLayout tilConfirm = dialogView.findViewById(R.id.tilConfirmNewPassword);

        TextInputEditText edtCurrent = dialogView.findViewById(R.id.edtCurrentPassword);

        TextInputEditText edtNew = dialogView.findViewById(R.id.edtNewPassword);

        TextInputEditText edtConfirm = dialogView.findViewById(R.id.edtConfirmNewPassword);



        AlertDialog dialog = new AlertDialog.Builder(requireContext())

                .setTitle(R.string.change_password)

                .setView(dialogView)

                .setPositiveButton(R.string.save, null)

                .setNegativeButton(R.string.cancel, null)

                .create();



        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

            AuthUiHelper.clearFieldErrors(tilCurrent, tilNew, tilConfirm);



            String current = textOf(edtCurrent);

            String newPass = textOf(edtNew);

            String confirm = textOf(edtConfirm);

            boolean valid = true;



            if (AuthValidator.isEmpty(current)) {

                tilCurrent.setError(getString(R.string.auth_error_empty_password));

                valid = false;

            }

            if (AuthValidator.isEmpty(newPass)) {

                tilNew.setError(getString(R.string.auth_error_empty_password));

                valid = false;

            } else if (!AuthValidator.isPasswordStrongEnough(newPass)) {

                tilNew.setError(getString(R.string.auth_error_short_password));

                valid = false;

            }

            if (!newPass.equals(confirm)) {

                tilConfirm.setError(getString(R.string.auth_error_password_mismatch));

                valid = false;

            }

            if (!valid) {

                return;

            }



            String email = user.getEmail();

            if (email == null || email.isEmpty()) {

                Toast.makeText(requireContext(), R.string.auth_error_invalid_email, Toast.LENGTH_SHORT).show();

                return;

            }



            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

            user.reauthenticate(EmailAuthProvider.getCredential(email, current))

                    .addOnCompleteListener(task -> {

                        if (!task.isSuccessful()) {

                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);

                            tilCurrent.setError(FirebaseErrorMapper.toMessage(task.getException()));

                            return;

                        }

                        user.updatePassword(newPass).addOnCompleteListener(updateTask -> {

                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);

                            if (updateTask.isSuccessful()) {

                                Toast.makeText(requireContext(), R.string.change_password_success, Toast.LENGTH_LONG).show();

                                dialog.dismiss();

                            } else {

                                Toast.makeText(requireContext(),

                                        FirebaseErrorMapper.toMessage(updateTask.getException()),

                                        Toast.LENGTH_LONG).show();

                            }

                        });

                    });

        }));

        dialog.show();

    }



    private static boolean hasEmailPasswordProvider(FirebaseUser user) {

        for (UserInfo profile : user.getProviderData()) {

            if (EmailAuthProvider.PROVIDER_ID.equals(profile.getProviderId())) {

                return true;

            }

        }

        return false;

    }



    private static String textOf(TextInputEditText editText) {

        return editText.getText() != null ? editText.getText().toString() : "";

    }



    private void logout() {

        TransactionRepositoryImpl.getInstance().clearLocalDataSync(requireContext());
        SessionPrefs.clearLastUserId(requireContext());

        FirebaseAuth.getInstance().signOut();

        TokenHolder.clear();

        NotificationStore.INSTANCE.clear();

        SessionPrefs.setOnboardingDone(requireContext());



        String webClientId = getString(R.string.default_web_client_id);
        GoogleSignInOptions.Builder gsoBuilder =
                new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestEmail();
        if (!TextUtils.isEmpty(webClientId)) {
            gsoBuilder.requestIdToken(webClientId);
        }
        GoogleSignInOptions gso = gsoBuilder.build();

        GoogleSignInClient client = GoogleSignIn.getClient(requireActivity(), gso);

        client.revokeAccess().addOnCompleteListener(t -> client.signOut().addOnCompleteListener(task -> {

            Intent intent = new Intent(requireContext(), LoginActivity.class);

            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            startActivity(intent);

            requireActivity().finish();

        }));

    }

}


