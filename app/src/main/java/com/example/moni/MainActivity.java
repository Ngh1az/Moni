package com.example.moni;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1800L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView imgLogo = findViewById(R.id.imgLogo);
        TextView txtLogo = findViewById(R.id.txtLogo);

        imgLogo.setAlpha(0f);
        imgLogo.setScaleX(0.88f);
        imgLogo.setScaleY(0.88f);
        imgLogo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(650L)
                .setInterpolator(new OvershootInterpolator(0.9f))
                .start();

        txtLogo.setAlpha(0f);
        txtLogo.setTranslationY(18f);
        txtLogo.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(180L)
                .setDuration(520L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        new Handler(Looper.getMainLooper()).postDelayed(this::routeNextScreen, SPLASH_DELAY_MS);
    }

    private void routeNextScreen() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            AuthSession.completeSignIn(this, new AuthSession.AuthCallback() {
                @Override
                public void onSuccess() {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    AuthSession.navigateToHome(MainActivity.this);
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                        AuthSession.navigateToHome(MainActivity.this);
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                        finish();
                        return;
                    }
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                    finish();
                }
            });
            return;
        }

        Intent intent;
        if (SessionPrefs.isOnboardingDone(this)) {
            intent = new Intent(this, LoginActivity.class);
        } else {
            intent = new Intent(this, OnboardingActivity.class);
        }
        startActivity(intent);
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }
}
