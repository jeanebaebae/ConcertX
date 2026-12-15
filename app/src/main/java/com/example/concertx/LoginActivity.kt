package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.random.Random

class LoginActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var pendingUser: UserModel? = null

    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val user = pendingUser ?: return@registerForActivityResult
        if (granted) {
            sendOtpAndNavigate(user)
        } else {
            val otp = generateSixDigitOtp()
            android.util.Log.d("OTP_DEBUG", "Generated OTP: $otp")
            Toast.makeText(
                this,
                "SMS permission denied. OTP will still be generated for testing.",
                Toast.LENGTH_SHORT
            ).show()
            navigateToOtpPage(user, otp)
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        dbHelper = DatabaseHelper(this)

        val etUsername = findViewById<EditText>(R.id.et_login_username)
        val etPassword = findViewById<EditText>(R.id.et_login_password)
        val btnLogin = findViewById<Button>(R.id.btn_login)
        val tvGoRegister = findViewById<TextView>(R.id.tv_go_register)

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString()

            if (username.isEmpty()) {
                Toast.makeText(this, "Username must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                Toast.makeText(this, "Password must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = dbHelper.authenticateUser(username, password)
            if (user == null) {
                Toast.makeText(this, "Invalid username or password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            pendingUser = user
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED
            ) {
                sendOtpAndNavigate(user)
            } else {
                smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
            }
        }

        tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun generateSixDigitOtp(): String {
        val code = Random.nextInt(100000, 1000000)
        return code.toString()
    }

    private fun sendOtpAndNavigate(user: UserModel) {
        val otp = generateSixDigitOtp()
        val message = "Your ConcertX OTP code is: $otp"

        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(user.phoneNumber, null, message, null, null)
            Toast.makeText(this, "OTP sent to ${user.phoneNumber}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "SMS failed on device/emulator (OTP: $otp)",
                Toast.LENGTH_LONG
            ).show()
        }

        navigateToOtpPage(user, otp)
    }

    private fun navigateToOtpPage(user: UserModel, otp: String) {
        val intent = Intent(this, OtpActivity::class.java).apply {
            putExtra("USER_ID", user.userId)
            putExtra("PHONE_NUMBER", user.phoneNumber)
            putExtra("OTP_CODE", otp)
            putExtra("OTP_SENT_AT", System.currentTimeMillis())
        }
        startActivity(intent)
    }
}