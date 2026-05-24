package com.example.moni;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_REFRESH_LIST = "refresh_list";
    public static final String EXTRA_OPEN_QUICK_ADD = "open_quick_add";

    private static final String TAG_HOME = "home";
    private static final String TAG_RECORDS = "records";
    private static final String TAG_NOTIFICATIONS = "notifications";
    private static final String TAG_SETTINGS = "settings";

    private FirebaseAuth mAuth;
    private ShapeableImageView imgAvatar;
    private TextView txtPageTitle;
    private ImageView navHome;
    private ImageView navRecords;
    private ImageView navNotifications;
    private ImageView navSettings;
    private FrameLayout navHomeContainer;
    private FrameLayout navRecordsContainer;
    private FrameLayout navNotificationsContainer;
    private FrameLayout navSettingsContainer;
    private View dotNotification;
    private View bottomNavShell;
    private FloatingActionButton fabAdd;
    private String currentTab = TAG_HOME;

    private HomeFragment homeFragment;
    private RecordsFragment recordsFragment;
    private NotificationsFragment notificationsFragment;
    private SettingsFragment settingsFragment;

    private final ActivityResultLauncher<Intent> addExpenseLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() != RESULT_OK) {
                            return;
                        }
                        if (homeFragment != null) {
                            homeFragment.refresh();
                        }
                        if (recordsFragment != null) {
                            recordsFragment.loadStats();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        setContentView(R.layout.activity_main_shell);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        bindShellViews();
        setupImeHandling();
        setupHeader();
        setupBottomNav();
        setupFab();

        if (savedInstanceState == null) {
            switchTab(TAG_HOME);
        } else {
            restoreFragmentRefs();
        }

        FcmHelper.INSTANCE.requestPermissionIfNeeded(this);
        FcmHelper.INSTANCE.registerToken(this);
        updateNotificationBadge();

        handleDeepLink(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDeepLink(intent);
    }

    private void handleDeepLink(Intent intent) {
        if (intent == null) return;
        String noteId = intent.getStringExtra(ExpenseDetailActivity.EXTRA_NOTE_ID);
        if (noteId != null) {
            Intent detail = new Intent(this, ExpenseDetailActivity.class);
            detail.putExtra(ExpenseDetailActivity.EXTRA_NOTE_ID, noteId);
            startActivity(detail);
        }
        if (intent.getBooleanExtra(EXTRA_REFRESH_LIST, false) && homeFragment != null) {
            homeFragment.refresh();
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)) {
            QuickAddBottomSheet sheet = new QuickAddBottomSheet();
            sheet.setSavedListener(() -> {
                if (homeFragment != null) homeFragment.refresh();
                if (recordsFragment != null) recordsFragment.loadStats();
            });
            sheet.show(getSupportFragmentManager(), "quick_add_widget");
        }
    }

    private void bindShellViews() {
        txtPageTitle = findViewById(R.id.txtPageTitle);
        imgAvatar = findViewById(R.id.imgAvatar);
        navHome = findViewById(R.id.navHome);
        navRecords = findViewById(R.id.navRecords);
        navNotifications = findViewById(R.id.navNotifications);
        navSettings = findViewById(R.id.navSettings);
        navHomeContainer = findViewById(R.id.navHomeContainer);
        navRecordsContainer = findViewById(R.id.navRecordsContainer);
        navNotificationsContainer = findViewById(R.id.navNotificationsContainer);
        navSettingsContainer = findViewById(R.id.navSettingsContainer);
        dotNotification = findViewById(R.id.dotNotification);
        bottomNavShell = findViewById(R.id.bottomNavShell);
        fabAdd = findViewById(R.id.fabAdd);
    }

    private void setupImeHandling() {
        View root = findViewById(R.id.rootShell);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            Insets system = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            v.setPadding(0, system.top, 0, imeVisible ? ime.bottom : 0);
            bottomNavShell.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void setupHeader() {
        ImageButton btnThemeToggle = findViewById(R.id.btnThemeToggle);
        refreshAvatar();
        imgAvatar.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        updateThemeIcon(btnThemeToggle);
        btnThemeToggle.setOnClickListener(v -> {
            ThemeHelper.toggle(this);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAvatar();
        ImageButton btnThemeToggle = findViewById(R.id.btnThemeToggle);
        if (btnThemeToggle != null) {
            updateThemeIcon(btnThemeToggle);
        }
        updateNotificationBadge();
    }

    private void refreshAvatar() {
        if (imgAvatar != null) {
            AvatarLoader.load(imgAvatar, mAuth.getCurrentUser());
        }
    }

    private void setupBottomNav() {
        navHomeContainer.setOnClickListener(v -> switchTab(TAG_HOME));
        navRecordsContainer.setOnClickListener(v -> switchTab(TAG_RECORDS));
        navNotificationsContainer.setOnClickListener(v -> {
            NotificationStore.INSTANCE.markAllRead();
            switchTab(TAG_NOTIFICATIONS);
            updateNotificationBadge();
        });
        navSettingsContainer.setOnClickListener(v -> switchTab(TAG_SETTINGS));
    }

    private void setupFab() {
        fabAdd.setOnClickListener(v -> {
            AnimationHelper.pressScale(fabAdd);
            QuickAddBottomSheet sheet = new QuickAddBottomSheet();
            sheet.setSavedListener(() -> {
                if (homeFragment != null) homeFragment.refresh();
                if (recordsFragment != null) recordsFragment.loadStats();
            });
            sheet.show(getSupportFragmentManager(), "quick_add");
        });
        fabAdd.setOnLongClickListener(v -> {
            addExpenseLauncher.launch(new Intent(this, ExpenseFormActivity.class));
            return true;
        });
    }

    private void restoreFragmentRefs() {
        homeFragment = (HomeFragment) getSupportFragmentManager().findFragmentByTag(TAG_HOME);
        recordsFragment = (RecordsFragment) getSupportFragmentManager().findFragmentByTag(TAG_RECORDS);
        notificationsFragment = (NotificationsFragment) getSupportFragmentManager()
                .findFragmentByTag(TAG_NOTIFICATIONS);
        settingsFragment = (SettingsFragment) getSupportFragmentManager().findFragmentByTag(TAG_SETTINGS);

        if (homeFragment != null && homeFragment.isVisible()) {
            currentTab = TAG_HOME;
        } else if (recordsFragment != null && recordsFragment.isVisible()) {
            currentTab = TAG_RECORDS;
        } else if (notificationsFragment != null && notificationsFragment.isVisible()) {
            currentTab = TAG_NOTIFICATIONS;
        } else if (settingsFragment != null && settingsFragment.isVisible()) {
            currentTab = TAG_SETTINGS;
        } else if (homeFragment != null) {
            currentTab = TAG_HOME;
        } else {
            switchTab(TAG_HOME);
            return;
        }
        updateNavSelection(currentTab);
    }

    public void switchTab(String tab) {
        if (tab.equals(currentTab)) {
            Fragment visible = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
            if (visible != null && visible.isVisible()) {
                return;
            }
        }

        currentTab = tab;
        Fragment target;
        String title;

        switch (tab) {
            case TAG_RECORDS:
                target = getOrCreateFragment(TAG_RECORDS);
                title = getString(R.string.tab_stats);
                break;
            case TAG_NOTIFICATIONS:
                target = getOrCreateFragment(TAG_NOTIFICATIONS);
                title = getString(R.string.tab_notifications);
                break;
            case TAG_SETTINGS:
                target = getOrCreateFragment(TAG_SETTINGS);
                title = getString(R.string.tab_settings);
                break;
            case TAG_HOME:
            default:
                target = getOrCreateFragment(TAG_HOME);
                title = getString(R.string.app_name);
                tab = TAG_HOME;
                break;
        }

        txtPageTitle.animate().alpha(0f).setDuration(100L).withEndAction(() -> {
            txtPageTitle.setText(title);
            txtPageTitle.animate().alpha(1f).setDuration(180L).start();
        }).start();

        androidx.fragment.app.FragmentTransaction tx = getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.fade_in, R.anim.fade_out, R.anim.fade_in, R.anim.fade_out);

        Fragment[] all = {homeFragment, recordsFragment, notificationsFragment, settingsFragment};
        for (Fragment fragment : all) {
            if (fragment != null && fragment.isAdded()) {
                tx.hide(fragment);
            }
        }

        if (!target.isAdded()) {
            tx.add(R.id.fragmentContainer, target, tab);
        }
        tx.show(target);
        tx.commit();

        currentTab = tab;
        updateNavSelection(tab);
    }

    private Fragment getOrCreateFragment(String tag) {
        Fragment existing = getSupportFragmentManager().findFragmentByTag(tag);
        switch (tag) {
            case TAG_RECORDS:
                if (recordsFragment == null) {
                    recordsFragment = existing instanceof RecordsFragment
                            ? (RecordsFragment) existing : new RecordsFragment();
                }
                return recordsFragment;
            case TAG_NOTIFICATIONS:
                if (notificationsFragment == null) {
                    notificationsFragment = existing instanceof NotificationsFragment
                            ? (NotificationsFragment) existing : new NotificationsFragment();
                }
                return notificationsFragment;
            case TAG_SETTINGS:
                if (settingsFragment == null) {
                    settingsFragment = existing instanceof SettingsFragment
                            ? (SettingsFragment) existing : new SettingsFragment();
                }
                return settingsFragment;
            case TAG_HOME:
            default:
                if (homeFragment == null) {
                    homeFragment = existing instanceof HomeFragment
                            ? (HomeFragment) existing : new HomeFragment();
                }
                return homeFragment;
        }
    }

    private void updateNavSelection(String tab) {
        int inactive = ContextCompat.getColor(this, R.color.nav_inactive);
        int active = ContextCompat.getColor(this, R.color.primary);

        setNavItemState(navHome, navHomeContainer, inactive, false);
        setNavItemState(navRecords, navRecordsContainer, inactive, false);
        setNavItemState(navNotifications, navNotificationsContainer, inactive, false);
        setNavItemState(navSettings, navSettingsContainer, inactive, false);

        switch (tab) {
            case TAG_RECORDS:
                setNavItemState(navRecords, navRecordsContainer, active, true);
                break;
            case TAG_NOTIFICATIONS:
                setNavItemState(navNotifications, navNotificationsContainer, active, true);
                break;
            case TAG_SETTINGS:
                setNavItemState(navSettings, navSettingsContainer, active, true);
                break;
            default:
                setNavItemState(navHome, navHomeContainer, active, true);
                break;
        }
    }

    private void setNavItemState(ImageView icon, FrameLayout container, int color, boolean selected) {
        icon.setColorFilter(color);
        container.setSelected(selected);
        container.setAlpha(selected ? 1f : 0.85f);
        if (selected) {
            AnimationHelper.bounceSelect(icon);
        }
    }

    public void updateNotificationBadge() {
        dotNotification.setVisibility(
                NotificationStore.INSTANCE.hasUnread() ? View.VISIBLE : View.GONE);
    }

    private void updateThemeIcon(ImageButton btn) {
        btn.setImageResource(ThemeHelper.isDarkMode(this)
                ? R.drawable.ic_light_mode : R.drawable.ic_dark_mode);
    }
}
