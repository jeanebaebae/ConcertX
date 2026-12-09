package com.example.concertx // sesuaikan package kamu

data class UserModel(
    val userId: Int,
    val email: String,
    val username: String,
    val phoneNumber: String,
    val password: String
)

data class ConcertModel(
    val concertId: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val date: String,
    val price: Int,
    val image: String,
    val description: String,
    val stock: Int
)

data class TransactionItemModel(
    val transactionId: Int,
    val userId: Int,
    val concertId: Int,
    val quantity: Int,
    val title: String,
    val venue: String,
    val date: String,
    val image: String,
    val price: Int
)