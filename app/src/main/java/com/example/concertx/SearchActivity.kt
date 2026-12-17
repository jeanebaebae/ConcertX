package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SearchActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: ConcertAdapter
    private lateinit var tvNoConcerts: TextView
    private lateinit var rvResults: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)

        // Agar header biru penuh sampai atas tapi teks tidak tertutup status bar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.header_search)) { v, insets ->
            val statusBar = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBar.top, v.paddingRight, v.paddingBottom)
            insets
        }

        // Agar bagian bawah list tidak tertutup navigation bar atau keyboard
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_search)) { v, insets ->
            val bottomInsets = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bottomInsets.left, 0, bottomInsets.right, bottomInsets.bottom)
            insets
        }

        dbHelper = DatabaseHelper(this)

        val etSearch = findViewById<EditText>(R.id.et_search_keyword)
        tvNoConcerts = findViewById(R.id.tv_no_concerts)
        rvResults = findViewById(R.id.rv_search_results)

        adapter = ConcertAdapter(emptyList()) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra("CONCERT_ID", concert.concertId)
            }
            startActivity(intent)
        }

        rvResults.layoutManager = LinearLayoutManager(this)
        rvResults.adapter = adapter

        // Tampilkan semua konser lokal saat awal dibuka
        filterConcerts("")

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterConcerts(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterConcerts(keyword: String) {
        val results = if (keyword.isBlank()) {
            dbHelper.getAllConcerts()
        } else {
            dbHelper.searchConcerts(keyword)
        }

        if (results.isEmpty()) {
            tvNoConcerts.visibility = View.VISIBLE
            rvResults.visibility = View.GONE
        } else {
            tvNoConcerts.visibility = View.GONE
            rvResults.visibility = View.VISIBLE
            adapter.updateData(results)
        }
    }
}
