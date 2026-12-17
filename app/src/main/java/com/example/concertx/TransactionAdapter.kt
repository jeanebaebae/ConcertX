package com.example.concertx

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class TransactionAdapter(
    private var items: List<TransactionItemModel>,
    private val onUpdateQuantity: (TransactionItemModel, Int) -> Unit,
    private val onDeleteTransaction: (TransactionItemModel) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPoster: ImageView = itemView.findViewById(R.id.iv_tx_poster)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_tx_title)
        val tvVenue: TextView = itemView.findViewById(R.id.tv_tx_venue)
        val tvDate: TextView = itemView.findViewById(R.id.tv_tx_date)
        val tvQty: TextView = itemView.findViewById(R.id.tv_tx_qty)
        val etUpdateQty: EditText = itemView.findViewById(R.id.et_update_qty)
        val btnUpdate: Button = itemView.findViewById(R.id.btn_update_tx)
        val btnDelete: Button = itemView.findViewById(R.id.btn_delete_tx)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitle.text = item.title
        holder.tvVenue.text = item.venue
        holder.tvDate.text = item.date
        holder.tvQty.text = "Quantity: ${item.quantity}"
        holder.etUpdateQty.setText(item.quantity.toString())
        holder.etUpdateQty.error = null

        val imageModel = resolveConcertAssetImage(item)
        Glide.with(holder.itemView.context)
            .load(imageModel)
            .placeholder(R.color.blue_soft)
            .error(R.color.blue_soft)
            .into(holder.ivPoster)

        holder.btnUpdate.setOnClickListener {
            val rawInput = holder.etUpdateQty.text.toString().trim()
            if (rawInput.isEmpty()) {
                holder.etUpdateQty.error = "Quantity must be filled"
                return@setOnClickListener
            }

            val qty = rawInput.toIntOrNull()
            if (qty == null || qty <= 0) {
                holder.etUpdateQty.error = "Quantity must be a number and more than 0"
                return@setOnClickListener
            }

            holder.etUpdateQty.error = null
            onUpdateQuantity(item, qty)
        }

        holder.btnDelete.setOnClickListener {
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to delete this transaction for ${item.title}?")
                .setPositiveButton("Delete") { _, _ ->
                    onDeleteTransaction(item)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newList: List<TransactionItemModel>) {
        items = newList
        notifyDataSetChanged()
    }

    private fun resolveConcertAssetImage(item: TransactionItemModel): Any {
        val combined = "${item.title} ${item.image}".lowercase()
        val raw = item.image.trim()
        return when {
            combined.contains("lany") -> "file:///android_asset/lany.jpg"
            combined.contains("niki") -> "file:///android_asset/niki.jpg"
            combined.contains("tulus") -> "file:///android_asset/tulus.jpg"
            raw.startsWith("http://") ||
                    raw.startsWith("https://") ||
                    raw.startsWith("file:///android_asset/") -> raw
            raw.isNotEmpty() -> {
                val fileName = raw
                    .removePrefix("asset/")
                    .removePrefix("assets/")
                    .removePrefix("/")
                "file:///android_asset/$fileName"
            }
            else -> R.color.blue_soft
        }
    }
}
