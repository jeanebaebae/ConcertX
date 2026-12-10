package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: ConcertAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = DatabaseHelper(requireContext())

        val ivSearch = view.findViewById<ImageView>(R.id.iv_search)
        val rvConcerts = view.findViewById<RecyclerView>(R.id.rv_concerts)

        adapter = ConcertAdapter(emptyList()) { concert ->
            val intent = Intent(requireContext(), ConcertDetailActivity::class.java).apply {
                putExtra("CONCERT_ID", concert.concertId)
            }
            startActivity(intent)
        }

        rvConcerts.layoutManager = LinearLayoutManager(requireContext())
        rvConcerts.adapter = adapter

        ivSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        loadConcerts()
    }

    override fun onResume() {
        super.onResume()
        val cached = dbHelper.getAllConcerts()
        if (cached.isNotEmpty()) {
            adapter.updateData(cached)
        }
    }

    private fun loadConcerts() {
        val fetcher = ConcertFetcher(requireContext())
        fetcher.fetchAndSaveConcerts(
            dbHelper = dbHelper,
            forceRefresh = false,
            onSuccess = { concerts ->
                if (isAdded) {
                    adapter.updateData(concerts)
                }
            },
            onError = { message ->
                if (isAdded) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    val fallback = dbHelper.getAllConcerts()
                    if (fallback.isNotEmpty()) {
                        adapter.updateData(fallback)
                    }
                }
            }
        )
    }
}