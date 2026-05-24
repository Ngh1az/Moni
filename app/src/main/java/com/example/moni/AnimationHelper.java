package com.example.moni;

import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.transition.AutoTransition;
import androidx.transition.Transition;
import androidx.transition.TransitionManager;

import com.google.android.material.progressindicator.LinearProgressIndicator;

public final class AnimationHelper {

    private static final long DURATION_SHORT = 140L;
    private static final long DURATION_MED = 200L;
    private static final long DURATION_LONG = 280L;
    private static final AccelerateDecelerateInterpolator ACCEL_DECEL = new AccelerateDecelerateInterpolator();
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator();
    private static final FastOutSlowInInterpolator FAST_OUT_SLOW_IN = new FastOutSlowInInterpolator();

    private AnimationHelper() {
    }

    public static void fadeIn(View view) {
        fadeIn(view, 0L);
    }

    public static void fadeIn(View view, long delayMs) {
        if (view == null) return;
        view.animate().cancel();
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .alpha(1f)
                .setStartDelay(delayMs)
                .setDuration(DURATION_MED)
                .setInterpolator(DECEL)
                .start();
    }

    public static void fadeOut(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.animate()
                .alpha(0f)
                .setDuration(DURATION_SHORT)
                .setInterpolator(ACCEL_DECEL)
                .withEndAction(() -> {
                    view.setVisibility(View.GONE);
                    view.setAlpha(1f);
                })
                .start();
    }

    public static void crossfadeVisibility(View show, View hide) {
        if (hide != null && hide.getVisibility() == View.VISIBLE) {
            fadeOut(hide);
        }
        fadeIn(show);
    }

    public static void togglePanel(ViewGroup parent, View panel, boolean open) {
        if (parent == null || panel == null) return;
        Transition transition = new AutoTransition();
        transition.setDuration(DURATION_MED);
        transition.setInterpolator(FAST_OUT_SLOW_IN);
        TransitionManager.beginDelayedTransition(parent, transition);
        panel.setVisibility(open ? View.VISIBLE : View.GONE);
    }

    public static void pressScale(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.animate()
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(80L)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(110L)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start())
                .start();
    }

    public static void bounceSelect(View view) {
        if (view == null) return;
        view.animate().cancel();
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.animate()
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(90L)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(120L)
                        .setInterpolator(FAST_OUT_SLOW_IN)
                        .start())
                .start();
    }

    public static void slideUpFadeIn(View view, long delayMs) {
        if (view == null) return;
        view.animate().cancel();
        view.setAlpha(0f);
        view.setTranslationY(24f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(DURATION_LONG)
                .setInterpolator(DECEL)
                .start();
    }

    public static void animateProgress(LinearProgressIndicator indicator, int progress) {
        if (indicator == null) return;
        indicator.setProgressCompat(progress, true);
    }

    public static void revealItem(View itemView, int position) {
        if (itemView == null) return;
        Object tag = itemView.getTag(R.id.tag_anim_done);
        if (Boolean.TRUE.equals(tag)) return;
        itemView.setTag(R.id.tag_anim_done, true);
        if (position > 8) {
            itemView.setAlpha(1f);
            itemView.setTranslationY(0f);
            return;
        }
        itemView.setAlpha(0f);
        itemView.setTranslationY(10f);
        long delay = Math.min(position * 18L, 120L);
        itemView.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(170L)
                .setInterpolator(FAST_OUT_SLOW_IN)
                .start();
    }

    public static void resetItemAnimation(View itemView) {
        if (itemView != null) {
            itemView.setTag(R.id.tag_anim_done, null);
        }
    }

    public static void removeView(View view, Runnable onEnd) {
        if (view == null) {
            if (onEnd != null) onEnd.run();
            return;
        }
        view.animate().cancel();
        view.animate()
                .alpha(0f)
                .translationX(-view.getWidth() * 0.25f)
                .scaleX(0.94f)
                .scaleY(0.94f)
                .setDuration(DURATION_SHORT)
                .setInterpolator(ACCEL_DECEL)
                .withEndAction(() -> {
                    if (onEnd != null) onEnd.run();
                })
                .start();
    }
}
