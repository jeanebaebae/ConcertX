package com.example.concertx

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.bumptech.glide.Glide
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var dbHelper: DatabaseHelper
    private var currentConcert: ConcertModel? = null
    private var concertId: Int = -1

    private lateinit var tvStock: TextView
    private lateinit var etQuantity: EditText
    private lateinit var btnBuy: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert_detail)

        val rootLayout = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, windowInsets ->
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val bottomInset = maxOf(systemBars.bottom, ime.bottom)
            view.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right,
                bottom = bottomInset
            )
            windowInsets
        }

        dbHelper = DatabaseHelper(this)
        concertId = intent.getIntExtra("CONCERT_ID", -1)

        val ivPoster = findViewById<ImageView>(R.id.iv_detail_poster)
        val tvTitle = findViewById<TextView>(R.id.tv_detail_title)
        val tvVenue = findViewById<TextView>(R.id.tv_detail_venue)
        val tvCity = findViewById<TextView>(R.id.tv_detail_city)
        val tvDate = findViewById<TextView>(R.id.tv_detail_date)
        val tvPrice = findViewById<TextView>(R.id.tv_detail_price)
        val tvDescription = findViewById<TextView>(R.id.tv_detail_description)
        tvStock = findViewById(R.id.tv_detail_stock)
        etQuantity = findViewById(R.id.et_ticket_quantity)
        btnBuy = findViewById(R.id.btn_buy_ticket)

        currentConcert = dbHelper.getConcertById(concertId)
        val concert = currentConcert
        if (concert == null) {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        tvTitle.text = concert.title
        tvVenue.text = "Venue: ${concert.venue}"
        tvCity.text = "City: ${concert.city}"
        tvDate.text = "Date: ${concert.date}"
        tvPrice.text = "Price: Rp ${concert.price}"
        tvStock.text = "Available Stock: ${concert.stock}"
        tvDescription.text = concert.description

        val imageSource = resolveConcertAssetImage(concert)
        Glide.with(this)
            .load(imageSource)
            .placeholder(R.color.blue_soft)
            .error(R.color.blue_soft)
            .into(ivPoster)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map_venue) as SupportMapFragment
        mapFragment.getMapAsync(this)

        btnBuy.isEnabled = false
        etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val stockNow = currentConcert?.stock ?: 0
                val qty = s?.toString()?.trim()?.toIntOrNull()
                btnBuy.isEnabled = qty != null && qty > 0 && qty <= stockNow
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnBuy.setOnClickListener {
            handleBuyTicket()
        }
    }

    private fun resolveConcertAssetImage(concert: ConcertModel): Any {
        val combined = "${concert.title} ${concert.artist} ${concert.image}".lowercase()
        return when {
            combined.contains("lany") -> "file:///android_asset/lany.jpg"
            combined.contains("niki") -> "file:///android_asset/niki.jpg"
            combined.contains("tulus") -> "file:///android_asset/tulus.jpg"
            concert.image.trim().startsWith("http://") ||
                    concert.image.trim().startsWith("https://") ||
                    concert.image.trim().startsWith("file:///android_asset/") -> concert.image.trim()
            concert.image.trim().isNotEmpty() -> {
                val fileName = concert.image.trim()
                    .removePrefix("asset/")
                    .removePrefix("assets/")
                    .removePrefix("/")
                "file:///android_asset/$fileName"
            }
            else -> R.color.blue_soft
        }
    }


    private fun handleBuyTicket() {
        val concert = dbHelper.getConcertById(concertId) ?: return
        currentConcert = concert

        val rawQty = etQuantity.text.toString().trim()
        if (rawQty.isEmpty()) {
            Toast.makeText(this, "Quantity must be filled", Toast.LENGTH_SHORT).show()
            return
        }

        val qty = rawQty.toIntOrNull()
        if (qty == null || qty <= 0) {
            Toast.makeText(this, "Quantity must be a number and more than 0", Toast.LENGTH_SHORT).show()
            return
        }

        if (qty > concert.stock) {
            Toast.makeText(this, "Quantity exceeds available stock (${concert.stock})", Toast.LENGTH_SHORT).show()
            return
        }

        val prefs = getSharedPreferences("concertx_session", Context.MODE_PRIVATE)
        val userId = prefs.getInt("user_id", 1)

        val success = dbHelper.buyTicketTransaction(userId, concert.concertId, qty)
        if (success) {
            Toast.makeText(this, "Ticket purchased successfully!", Toast.LENGTH_SHORT).show()
            val updatedConcert = dbHelper.getConcertById(concert.concertId)
            currentConcert = updatedConcert
            tvStock.text = "Available Stock: ${updatedConcert?.stock ?: 0}"
            etQuantity.setText("")
            btnBuy.isEnabled = false
        } else {
            Toast.makeText(this, "Failed to purchase ticket", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        val concert = currentConcert ?: return
        val venueLatLng = LatLng(concert.latitude, concert.longitude)
        googleMap.addMarker(
            MarkerOptions()
                .position(venueLatLng)
                .title(concert.venue)
        )
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(venueLatLng, 15f))
    }
}
