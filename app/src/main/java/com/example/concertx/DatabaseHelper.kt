package com.example.concertx

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "concertx.db"
        private const val DATABASE_VERSION = 1

        // Tables
        const val TABLE_USERS = "Users"
        const val TABLE_CONCERTS = "Concerts"
        const val TABLE_TRANSACTION = "Transaction"

        // Users columns
        const val COL_USER_ID = "UserID"
        const val COL_EMAIL = "Email"
        const val COL_USERNAME = "Username"
        const val COL_PHONE = "PhoneNumber"
        const val COL_PASSWORD = "Password"

        // Concerts columns
        const val COL_CONCERT_ID = "ConcertID"
        const val COL_TITLE = "Title"
        const val COL_ARTIST = "Artist"
        const val COL_VENUE = "Venue"
        const val COL_CITY = "City"
        const val COL_LATITUDE = "Latitude"
        const val COL_LONGITUDE = "Longitude"
        const val COL_DATE = "Date"
        const val COL_PRICE = "Price"
        const val COL_IMAGE = "Image"
        const val COL_DESCRIPTION = "Description"
        const val COL_STOCK = "Stock"

        // Transaction columns
        const val COL_TRANSACTION_ID = "TransactionID"
        const val COL_TX_USER_ID = "UserId"
        const val COL_TX_CONCERT_ID = "ConcertId"
        const val COL_QUANTITY = "Quantity"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_EMAIL VARCHAR(255) NOT NULL,
                $COL_USERNAME VARCHAR(255) NOT NULL UNIQUE,
                $COL_PHONE VARCHAR(255) NOT NULL,
                $COL_PASSWORD VARCHAR(255) NOT NULL
            )
        """.trimIndent()

        val createConcertsTable = """
            CREATE TABLE $TABLE_CONCERTS (
                $COL_CONCERT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE VARCHAR(255) NOT NULL,
                $COL_ARTIST VARCHAR(255) NOT NULL,
                $COL_VENUE VARCHAR(255) NOT NULL,
                $COL_CITY VARCHAR(255) NOT NULL,
                $COL_LATITUDE REAL NOT NULL,
                $COL_LONGITUDE REAL NOT NULL,
                $COL_DATE VARCHAR(255) NOT NULL,
                $COL_PRICE INTEGER NOT NULL,
                $COL_IMAGE VARCHAR(255) NOT NULL,
                $COL_DESCRIPTION VARCHAR(255) NOT NULL,
                $COL_STOCK INTEGER NOT NULL
            )
        """.trimIndent()

        val createTransactionTable = """
            CREATE TABLE "$TABLE_TRANSACTION" (
                $COL_TRANSACTION_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TX_USER_ID INTEGER NOT NULL,
                $COL_TX_CONCERT_ID INTEGER NOT NULL,
                $COL_QUANTITY INTEGER NOT NULL,
                FOREIGN KEY ($COL_TX_USER_ID) REFERENCES $TABLE_USERS($COL_USER_ID),
                FOREIGN KEY ($COL_TX_CONCERT_ID) REFERENCES $TABLE_CONCERTS($COL_CONCERT_ID)
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createConcertsTable)
        db.execSQL(createTransactionTable)

        // Dummy user sementara untuk testing Home/Transaction/Profile sebelum Login selesai
        val dummyUser = ContentValues().apply {
            put(COL_EMAIL, "test@concertx.id")
            put(COL_USERNAME, "testuser")
            put(COL_PHONE, "081234567890")
            put(COL_PASSWORD, "12345")
        }
        db.insertWithOnConflict(TABLE_USERS, null, dummyUser, SQLiteDatabase.CONFLICT_IGNORE)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS \"$TABLE_TRANSACTION\"")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONCERTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    // --- CONCERTS ---

    fun isConcertsEmpty(): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_CONCERTS", null)
        cursor.use {
            return if (it.moveToFirst()) it.getInt(0) == 0 else true
        }
    }

    fun getConcertById(concertId: Int): ConcertModel? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_CONCERTS WHERE $COL_CONCERT_ID = ?",
            arrayOf(concertId.toString())
        )
        cursor.use {
            return if (it.moveToFirst()) {
                ConcertModel(
                    concertId = it.getInt(it.getColumnIndexOrThrow(COL_CONCERT_ID)),
                    title = it.getString(it.getColumnIndexOrThrow(COL_TITLE)),
                    artist = it.getString(it.getColumnIndexOrThrow(COL_ARTIST)),
                    venue = it.getString(it.getColumnIndexOrThrow(COL_VENUE)),
                    city = it.getString(it.getColumnIndexOrThrow(COL_CITY)),
                    latitude = it.getDouble(it.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = it.getDouble(it.getColumnIndexOrThrow(COL_LONGITUDE)),
                    date = it.getString(it.getColumnIndexOrThrow(COL_DATE)),
                    price = it.getInt(it.getColumnIndexOrThrow(COL_PRICE)),
                    image = it.getString(it.getColumnIndexOrThrow(COL_IMAGE)),
                    description = it.getString(it.getColumnIndexOrThrow(COL_DESCRIPTION)),
                    stock = it.getInt(it.getColumnIndexOrThrow(COL_STOCK))
                )
            } else {
                null
            }
        }
    }

    fun buyTicketTransaction(userId: Int, concertId: Int, quantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val concert = getConcertById(concertId) ?: return false
            if (quantity <= 0 || quantity > concert.stock) return false

            val txValues = ContentValues().apply {
                put(COL_TX_USER_ID, userId)
                put(COL_TX_CONCERT_ID, concertId)
                put(COL_QUANTITY, quantity)
            }
            val insertedId = db.insert("\"$TABLE_TRANSACTION\"", null, txValues)
            if (insertedId == -1L) return false

            val newStock = concert.stock - quantity
            val stockValues = ContentValues().apply {
                put(COL_STOCK, newStock)
            }
            val updatedRows = db.update(
                TABLE_CONCERTS,
                stockValues,
                "$COL_CONCERT_ID = ?",
                arrayOf(concertId.toString())
            )
            if (updatedRows <= 0) return false

            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun insertConcert(concert: ConcertModel): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_TITLE, concert.title)
            put(COL_ARTIST, concert.artist)
            put(COL_VENUE, concert.venue)
            put(COL_CITY, concert.city)
            put(COL_LATITUDE, concert.latitude)
            put(COL_LONGITUDE, concert.longitude)
            put(COL_DATE, concert.date)
            put(COL_PRICE, concert.price)
            put(COL_IMAGE, concert.image)
            put(COL_DESCRIPTION, concert.description)
            put(COL_STOCK, concert.stock)
        }
        return db.insert(TABLE_CONCERTS, null, values)
    }

    fun replaceAllConcerts(concerts: List<ConcertModel>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_CONCERTS, null, null)
            for (concert in concerts) {
                val values = ContentValues().apply {
                    put(COL_TITLE, concert.title)
                    put(COL_ARTIST, concert.artist)
                    put(COL_VENUE, concert.venue)
                    put(COL_CITY, concert.city)
                    put(COL_LATITUDE, concert.latitude)
                    put(COL_LONGITUDE, concert.longitude)
                    put(COL_DATE, concert.date)
                    put(COL_PRICE, concert.price)
                    put(COL_IMAGE, concert.image)
                    put(COL_DESCRIPTION, concert.description)
                    put(COL_STOCK, concert.stock)
                }
                db.insert(TABLE_CONCERTS, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllConcerts(): List<ConcertModel> {
        val list = mutableListOf<ConcertModel>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_CONCERTS ORDER BY $COL_CONCERT_ID ASC", null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    ConcertModel(
                        concertId = it.getInt(it.getColumnIndexOrThrow(COL_CONCERT_ID)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_TITLE)),
                        artist = it.getString(it.getColumnIndexOrThrow(COL_ARTIST)),
                        venue = it.getString(it.getColumnIndexOrThrow(COL_VENUE)),
                        city = it.getString(it.getColumnIndexOrThrow(COL_CITY)),
                        latitude = it.getDouble(it.getColumnIndexOrThrow(COL_LATITUDE)),
                        longitude = it.getDouble(it.getColumnIndexOrThrow(COL_LONGITUDE)),
                        date = it.getString(it.getColumnIndexOrThrow(COL_DATE)),
                        price = it.getInt(it.getColumnIndexOrThrow(COL_PRICE)),
                        image = it.getString(it.getColumnIndexOrThrow(COL_IMAGE)),
                        description = it.getString(it.getColumnIndexOrThrow(COL_DESCRIPTION)),
                        stock = it.getInt(it.getColumnIndexOrThrow(COL_STOCK))
                    )
                )
            }
        }
        return list
    }

    fun searchConcerts(keyword: String): List<ConcertModel> {
        val list = mutableListOf<ConcertModel>()
        val db = readableDatabase
        val queryPattern = "%${keyword.trim()}%"
        val cursor = db.rawQuery(
            """
            SELECT * FROM $TABLE_CONCERTS
            WHERE LOWER($COL_TITLE) LIKE LOWER(?)
               OR LOWER($COL_ARTIST) LIKE LOWER(?)
               OR LOWER($COL_CITY) LIKE LOWER(?)
            ORDER BY $COL_CONCERT_ID ASC
            """.trimIndent(),
            arrayOf(queryPattern, queryPattern, queryPattern)
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    ConcertModel(
                        concertId = it.getInt(it.getColumnIndexOrThrow(COL_CONCERT_ID)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_TITLE)),
                        artist = it.getString(it.getColumnIndexOrThrow(COL_ARTIST)),
                        venue = it.getString(it.getColumnIndexOrThrow(COL_VENUE)),
                        city = it.getString(it.getColumnIndexOrThrow(COL_CITY)),
                        latitude = it.getDouble(it.getColumnIndexOrThrow(COL_LATITUDE)),
                        longitude = it.getDouble(it.getColumnIndexOrThrow(COL_LONGITUDE)),
                        date = it.getString(it.getColumnIndexOrThrow(COL_DATE)),
                        price = it.getInt(it.getColumnIndexOrThrow(COL_PRICE)),
                        image = it.getString(it.getColumnIndexOrThrow(COL_IMAGE)),
                        description = it.getString(it.getColumnIndexOrThrow(COL_DESCRIPTION)),
                        stock = it.getInt(it.getColumnIndexOrThrow(COL_STOCK))
                    )
                )
            }
        }
        return list
    }

    // --- TRANSACTIONS ---

    fun getTransactionsByUser(userId: Int): List<TransactionItemModel> {
        val list = mutableListOf<TransactionItemModel>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT t.$COL_TRANSACTION_ID, t.$COL_TX_USER_ID, t.$COL_TX_CONCERT_ID, t.$COL_QUANTITY,
                   c.$COL_TITLE, c.$COL_VENUE, c.$COL_DATE, c.$COL_IMAGE, c.$COL_PRICE
            FROM "$TABLE_TRANSACTION" t
            INNER JOIN $TABLE_CONCERTS c ON t.$COL_TX_CONCERT_ID = c.$COL_CONCERT_ID
            WHERE t.$COL_TX_USER_ID = ?
            ORDER BY t.$COL_TRANSACTION_ID DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    TransactionItemModel(
                        transactionId = it.getInt(it.getColumnIndexOrThrow(COL_TRANSACTION_ID)),
                        userId = it.getInt(it.getColumnIndexOrThrow(COL_TX_USER_ID)),
                        concertId = it.getInt(it.getColumnIndexOrThrow(COL_TX_CONCERT_ID)),
                        quantity = it.getInt(it.getColumnIndexOrThrow(COL_QUANTITY)),
                        title = it.getString(it.getColumnIndexOrThrow(COL_TITLE)),
                        venue = it.getString(it.getColumnIndexOrThrow(COL_VENUE)),
                        date = it.getString(it.getColumnIndexOrThrow(COL_DATE)),
                        image = it.getString(it.getColumnIndexOrThrow(COL_IMAGE)),
                        price = it.getInt(it.getColumnIndexOrThrow(COL_PRICE))
                    )
                )
            }
        }
        return list
    }

    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_QUANTITY, newQuantity)
        }
        return db.update(
            "\"$TABLE_TRANSACTION\"",
            values,
            "$COL_TRANSACTION_ID = ?",
            arrayOf(transactionId.toString())
        ) > 0
    }

    fun deleteTransaction(transactionId: Int): Boolean {
        val db = writableDatabase
        return db.delete(
            "\"$TABLE_TRANSACTION\"",
            "$COL_TRANSACTION_ID = ?",
            arrayOf(transactionId.toString())
        ) > 0
    }


    // --- USER PROFILE ---

    fun getUserById(userId: Int): UserModel? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_USERS WHERE $COL_USER_ID = ?",
            arrayOf(userId.toString())
        )
        cursor.use {
            return if (it.moveToFirst()) {
                UserModel(
                    userId = it.getInt(it.getColumnIndexOrThrow(COL_USER_ID)),
                    email = it.getString(it.getColumnIndexOrThrow(COL_EMAIL)),
                    username = it.getString(it.getColumnIndexOrThrow(COL_USERNAME)),
                    phoneNumber = it.getString(it.getColumnIndexOrThrow(COL_PHONE)),
                    password = it.getString(it.getColumnIndexOrThrow(COL_PASSWORD))
                )
            } else {
                null
            }
        }
    }

    fun isUsernameExists(username: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT $COL_USER_ID FROM $TABLE_USERS WHERE LOWER($COL_USERNAME) = LOWER(?)",
            arrayOf(username.trim())
        )
        cursor.use {
            return it.moveToFirst()
        }
    }

    fun registerUser(username: String, password: String, email: String, phoneNumber: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USERNAME, username.trim())
            put(COL_PASSWORD, password)
            put(COL_EMAIL, email.trim())
            put(COL_PHONE, phoneNumber.trim())
        }
        return db.insert(TABLE_USERS, null, values)
    }

    fun authenticateUser(username: String, password: String): UserModel? {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_USERS WHERE $COL_USERNAME = ? AND $COL_PASSWORD = ?",
            arrayOf(username.trim(), password)
        )
        cursor.use {
            return if (it.moveToFirst()) {
                UserModel(
                    userId = it.getInt(it.getColumnIndexOrThrow(COL_USER_ID)),
                    email = it.getString(it.getColumnIndexOrThrow(COL_EMAIL)),
                    username = it.getString(it.getColumnIndexOrThrow(COL_USERNAME)),
                    phoneNumber = it.getString(it.getColumnIndexOrThrow(COL_PHONE)),
                    password = it.getString(it.getColumnIndexOrThrow(COL_PASSWORD))
                )
            } else {
                null
            }
        }
    }
}