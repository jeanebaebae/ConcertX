package com.example.concertx

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val dbHelper = DatabaseHelper(requireContext())
        val prefs = requireContext().getSharedPreferences("concertx_session", Context.MODE_PRIVATE)
        val userId = prefs.getInt("user_id", 1)

        val tvUsername = view.findViewById<TextView>(R.id.tv_profile_username)
        val tvEmail = view.findViewById<TextView>(R.id.tv_profile_email)
        val tvPhone = view.findViewById<TextView>(R.id.tv_profile_phone)
        val btnLogout = view.findViewById<Button>(R.id.btn_logout)

        val user = dbHelper.getUserById(userId)
        if (user != null) {
            tvUsername.text = user.username
            tvEmail.text = user.email
            tvPhone.text = user.phoneNumber
        }

        btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Logout") { _, _ ->
                    prefs.edit().clear().apply()
                    val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}