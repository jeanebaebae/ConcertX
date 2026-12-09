package com.example.concertx

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import org.json.JSONObject

class ConcertFetcher(private val context: Context) {

    companion object {
        const val CONCERTS_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    fun fetchAndSaveConcerts(
        dbHelper: DatabaseHelper,
        forceRefresh: Boolean = false,
        onSuccess: (List<ConcertModel>) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!forceRefresh && !dbHelper.isConcertsEmpty()) {
            onSuccess(dbHelper.getAllConcerts())
            return
        }

        val queue = Volley.newRequestQueue(context.applicationContext)

        val request = JsonArrayRequest(
            Request.Method.GET,
            CONCERTS_URL,
            null,
            { response ->
                try {
                    val parsedList = parseConcertsArray(response)
                    dbHelper.replaceAllConcerts(parsedList)
                    onSuccess(dbHelper.getAllConcerts())
                } catch (e: Exception) {
                    onError("Gagal memproses data JSON: ${e.message ?: "unknown error"}")
                }
            },
            { error ->
                onError("Gagal mengambil data dari server: ${error.message ?: "network error"}")
            }
        )

        queue.add(request)
    }

    private fun parseConcertsArray(array: JSONArray): List<ConcertModel> {
        val result = mutableListOf<ConcertModel>()
        for (i in 0 until array.length()) {
            val item: JSONObject = array.optJSONObject(i) ?: continue
            result.add(
                ConcertModel(
                    concertId = item.optInt("ConcertID", item.optInt("concertId", item.optInt("id", i + 1))),
                    title = item.optString("Title", item.optString("title", "")),
                    artist = item.optString("Artist", item.optString("artist", "")),
                    venue = item.optString("Venue", item.optString("venue", "")),
                    city = item.optString("City", item.optString("city", "")),
                    latitude = item.optDouble("Latitude", item.optDouble("latitude", 0.0)),
                    longitude = item.optDouble("Longitude", item.optDouble("longitude", 0.0)),
                    date = item.optString("Date", item.optString("date", "")),
                    price = item.optInt("Price", item.optInt("price", 0)),
                    image = item.optString("Image", item.optString("image", "")),
                    description = item.optString("Description", item.optString("description", "")),
                    stock = item.optInt("Stock", item.optInt("stock", 0))
                )
            )
        }
        return result
    }
}