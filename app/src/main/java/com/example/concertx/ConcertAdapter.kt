package com.example.concertx

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ConcertAdapter(
    private var concerts: List<ConcertModel>,
    private val onItemClick: (ConcertModel) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    class ConcertViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPoster: ImageView = itemView.findViewById(R.id.iv_concert_poster)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_concert_title)
        val tvVenue: TextView = itemView.findViewById(R.id.tv_concert_venue)
        val tvCity: TextView = itemView.findViewById(R.id.tv_concert_city)
        val tvDate: TextView = itemView.findViewById(R.id.tv_concert_date)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConcertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_concert, parent, false)
        return ConcertViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConcertViewHolder, position: Int) {
        val concert = concerts[position]
        holder.tvTitle.text = concert.title
        holder.tvVenue.text = concert.venue
        holder.tvCity.text = concert.city
        holder.tvDate.text = concert.date

        val imageModel = resolveConcertAssetImage(concert)
        Glide.with(holder.itemView.context)
            .load(imageModel)
            .placeholder(R.color.blue_soft)
            .error(R.color.blue_soft)
            .into(holder.ivPoster)

        holder.itemView.setOnClickListener {
            onItemClick(concert)
        }
    }

    override fun getItemCount(): Int = concerts.size

    fun updateData(newList: List<ConcertModel>) {
        concerts = newList
        notifyDataSetChanged()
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
}
