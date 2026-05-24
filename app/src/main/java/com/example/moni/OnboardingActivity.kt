package com.example.moni

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private val sliderHandler = Handler(Looper.getMainLooper())
    private lateinit var sliderRunnable: Runnable
    private val items = listOf(
        OnboardingItem(
            R.drawable.onboard1,
            "Quản lý tiền như một 'Boss'",
            "Ghi chép chi tiêu mỗi ngày để ví luôn rủng rỉnh như chú mèo này."
        ),
        OnboardingItem(
            R.drawable.onboard2,
            "Cảnh báo vung tay quá trán",
            "Moni sẽ nhắc nhở khi bạn tiêu quá đà, không để bạn phải 'chỉ tay' hối hận."
        ),
        OnboardingItem(
            R.drawable.onboard3,
            "Theo dõi dòng tiền cực dễ",
            "Nhìn lại chi tiêu để biết tiền đã đi đâu, giúp bạn sớm trở thành 'đại gia'."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.viewPager)
        val btnNext: Button = findViewById(R.id.btnNext)

        val adapter = OnboardingAdapter(items)
        viewPager.adapter = adapter

        btnNext.setOnClickListener {
            val currentItem = viewPager.currentItem
            if (currentItem < items.size - 1) {
                viewPager.currentItem = currentItem + 1
            } else {
                navigateToLogin()
            }
        }

        findViewById<TextView>(R.id.txtSkip)?.setOnClickListener {
            navigateToLogin()
        }

        // Setup auto-scroll
        sliderRunnable = Runnable {
            val nextItem = viewPager.currentItem + 1
            if (nextItem < items.size) {
                viewPager.currentItem = nextItem
                sliderHandler.postDelayed(sliderRunnable, 3000) // 3 seconds delay
            }
        }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateDots(position)
                btnNext.text = if (position == items.size - 1) {
                    getString(R.string.onboarding_start)
                } else {
                    getString(R.string.onboarding_next)
                }
                sliderHandler.removeCallbacks(sliderRunnable)
                if (position < items.size - 1) {
                    sliderHandler.postDelayed(sliderRunnable, 3000)
                }
            }
        })
    }

    private fun updateDots(position: Int) {
        val dot1: View = findViewById(R.id.dot1)
        val dot2: View = findViewById(R.id.dot2)
        val dot3: View = findViewById(R.id.dot3)

        dot1.setBackgroundResource(if (position == 0) R.drawable.dot_active else R.drawable.dot_inactive)
        dot2.setBackgroundResource(if (position == 1) R.drawable.dot_active else R.drawable.dot_inactive)
        dot3.setBackgroundResource(if (position == 2) R.drawable.dot_active else R.drawable.dot_inactive)

        dot1.layoutParams.width = if (position == 0) dpToPx(16) else dpToPx(6)
        dot2.layoutParams.width = if (position == 1) dpToPx(16) else dpToPx(6)
        dot3.layoutParams.width = if (position == 2) dpToPx(16) else dpToPx(6)

        dot1.requestLayout()
        dot2.requestLayout()
        dot3.requestLayout()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun navigateToLogin() {
        SessionPrefs.setOnboardingDone(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    override fun onPause() {
        super.onPause()
        sliderHandler.removeCallbacks(sliderRunnable)
    }

    override fun onResume() {
        super.onResume()
        if (viewPager.currentItem < items.size - 1) {
            sliderHandler.postDelayed(sliderRunnable, 3000)
        }
    }
}
