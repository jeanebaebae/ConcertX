package com.example.concertx

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class TransactionFragment : Fragment(R.layout.fragment_transaction) {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var adapter: TransactionAdapter
    private lateinit var tvEmpty: TextView
    private lateinit var rvTransactions: RecyclerView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = DatabaseHelper(requireContext())
        tvEmpty = view.findViewById(R.id.tv_empty_transaction)
        rvTransactions = view.findViewById(R.id.rv_transactions)

        adapter = TransactionAdapter(
            items = emptyList(),
            onUpdateQuantity = { item, newQty ->
                val updated = dbHelper.updateTransactionQuantity(item.transactionId, newQty)
                if (updated) {
                    Toast.makeText(requireContext(), "Quantity updated", Toast.LENGTH_SHORT).show()
                    refreshTransactions()
                } else {
                    Toast.makeText(requireContext(), "Failed to update quantity", Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteTransaction = { item ->
                val deleted = dbHelper.deleteTransaction(item.transactionId)
                if (deleted) {
                    Toast.makeText(requireContext(), "Transaction deleted", Toast.LENGTH_SHORT).show()
                    refreshTransactions()
                } else {
                    Toast.makeText(requireContext(), "Failed to delete transaction", Toast.LENGTH_SHORT).show()
                }
            }
        )

        rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        rvTransactions.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        refreshTransactions()
    }

    private fun refreshTransactions() {
        val prefs = requireContext().getSharedPreferences("concertx_session", Context.MODE_PRIVATE)
        val userId = prefs.getInt("user_id", 1) // default 1 untuk testing awal

        val list = dbHelper.getTransactionsByUser(userId)
        if (list.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvTransactions.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvTransactions.visibility = View.VISIBLE
            adapter.updateData(list)
        }
    }
}