package com.example.concertx

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Set dummy session sementara agar bisa langsung tes Home Page sebelum Login selesai
        val prefs = getSharedPreferences("concertx_session", Context.MODE_PRIVATE)
        if (!prefs.contains("user_id")) {
            prefs.edit().putInt("user_id", 1).apply()
        }

        val rootView = findViewById<View>(android.R.id.content)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav_view)

        // Terapkan top inset pada container fragment agar header/konten tidak tertutup status bar/cutout
        val fragmentContainer = findViewById<View>(R.id.home_fragment_container)
        ViewCompat.setOnApplyWindowInsetsListener(fragmentContainer) { view, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                top = bars.top,
                left = bars.left,
                right = bars.right
            )
            windowInsets
        }

        // Terapkan bottom inset pada BottomNavigationView agar tidak nabrak gesture/nav bar bawah
        ViewCompat.setOnApplyWindowInsetsListener(bottomNav) { view, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(bottom = bars.bottom)
            windowInsets
        }

        // Pastikan insets diteruskan ke child views
        ViewCompat.requestApplyInsets(rootView)

        if (savedInstanceState == null) {
            openFragment(HomeFragment())
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    openFragment(HomeFragment())
                    true
                }
                R.id.nav_transaction -> {
                    openFragment(TransactionFragment())
                    true
                }
                R.id.nav_profile -> {
                    openFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun openFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.home_fragment_container, fragment)
            .commit()
    }
}
