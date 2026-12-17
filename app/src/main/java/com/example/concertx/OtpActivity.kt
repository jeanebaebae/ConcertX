package com.example.concertx

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.telephony.SmsManager
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.random.Random

class OtpActivity : AppCompatActivity() {

    companion object {
        private const val OTP_EXPIRY_MILLIS = 3 * 60 * 1000L // 3 menit
        private const val RESEND_COOLDOWN_MILLIS = 30 * 1000L // 30 detik
        private const val MAX_RESEND_ATTEMPTS = 3
    }

    private var userId: Int = -1
    private var phoneNumber: String = ""
    private var currentOtp: String = ""
    private var otpSentAt: Long = 0L
    private var resendCount: Int = 0
    private var cooldownTimer: CountDownTimer? = null

    private lateinit var tvOtpInfo: TextView
    private lateinit var tvResendCode: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_otp)

        // Agar header biru penuh sampai atas tapi teks tidak menabrak status bar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.tv_otp_header)) { v, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBar.top, v.paddingRight, v.paddingBottom)
            insets
        }

        // Agar bagian bawah aman dari navigation bar dan keyboard
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_otp)) { v, insets ->
            val bottomInsets = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bottomInsets.left, 0, bottomInsets.right, bottomInsets.bottom)
            insets
        }

        userId = intent.getIntExtra("USER_ID", -1)
        phoneNumber = intent.getStringExtra("PHONE_NUMBER").orEmpty()
        currentOtp = intent.getStringExtra("OTP_CODE").orEmpty()
        otpSentAt = intent.getLongExtra("OTP_SENT_AT", System.currentTimeMillis())

        tvOtpInfo = findViewById(R.id.tv_otp_info)
        val etOtpCode = findViewById<EditText>(R.id.et_otp_code)
        val btnVerify = findViewById<Button>(R.id.btn_verify_otp)
        tvResendCode = findViewById(R.id.tv_resend_code)

        updateOtpDisplay()

        btnVerify.setOnClickListener {
            val inputOtp = etOtpCode.text.toString().trim()
            if (inputOtp.isEmpty()) {
                Toast.makeText(this, "OTP code must be filled", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val elapsed = System.currentTimeMillis() - otpSentAt
            if (elapsed > OTP_EXPIRY_MILLIS) {
                Toast.makeText(this, "OTP code has expired. Please resend.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (inputOtp != currentOtp) {
                Toast.makeText(this, "Invalid OTP code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Mulai session user lalu arahkan ke Home Page
            val prefs = getSharedPreferences("concertx_session", Context.MODE_PRIVATE)
            prefs.edit().putInt("user_id", userId).apply()

            Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }

        tvResendCode.setOnClickListener {
            if (!tvResendCode.isEnabled) return@setOnClickListener

            if (resendCount >= MAX_RESEND_ATTEMPTS) {
                Toast.makeText(
                    this,
                    "Maximum resend attempts ($MAX_RESEND_ATTEMPTS) reached.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            resendCount++
            currentOtp = Random.nextInt(100000, 1000000).toString()
            otpSentAt = System.currentTimeMillis()
            sendSmsOtp(phoneNumber, currentOtp)
            updateOtpDisplay()
            startResendCooldown()
        }
    }

    private fun updateOtpDisplay() {
        if (currentOtp.isNotEmpty()) {
            Log.d("OTP_DEBUG", "Active OTP for $phoneNumber: $currentOtp")
        }

        val baseInfo = if (phoneNumber.isNotEmpty()) {
            "Enter the 6-digit OTP code sent to $phoneNumber."
        } else {
            "Enter the 6-digit OTP code."
        }

        tvOtpInfo.text = baseInfo
    }

    private fun sendSmsOtp(phone: String, otp: String) {
        if (phone.isEmpty()) return
        val message = "Your ConcertX OTP code is: $otp"
        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            smsManager.sendTextMessage(phone, null, message, null, null)
            Toast.makeText(this, "New OTP sent via SMS", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to send SMS OTP. Please try again.", Toast.LENGTH_LONG).show()
        }
    }

    private fun startResendCooldown() {
        cooldownTimer?.cancel()
        tvResendCode.isEnabled = false

        cooldownTimer = object : CountDownTimer(RESEND_COOLDOWN_MILLIS, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = (millisUntilFinished / 1000L) + 1
                tvResendCode.text = "Resend Code (${secondsLeft}s)"
            }

            override fun onFinish() {
                tvResendCode.isEnabled = true
                tvResendCode.text = "Resend Code"
            }
        }.start()
    }

    override fun onDestroy() {
        cooldownTimer?.cancel()
        super.onDestroy()
    }
}
