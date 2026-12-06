package com.example.sahanerede

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL
import java.net.HttpURLConnection

object ExchangeRateApi {

    suspend fun getRates(): Map<String, ExchangeRate> =
        withContext(Dispatchers.IO) {

            val url = URL(
                "https://api.frankfurter.dev/v2/rates" +
                        "?base=TRY&quotes=USD,EUR"
            )

            val connection = url.openConnection()
                    as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            try {
                val response = connection.inputStream
                    .bufferedReader().use {
                        it.readText()
                    }

                val jsonArray = JSONArray(response)

                val rates = mutableMapOf<String, ExchangeRate>()

                for (i in 0 until jsonArray.length()) {

                    val item = jsonArray.getJSONObject(i)

                    val currency = item.getString("quote")

                    rates[currency] = ExchangeRate(
                        currency = currency,
                        rate = item.getDouble("rate"),
                        date = item.getString("date")
                    )
                }

                rates.toMap()

            } finally {
                connection.disconnect()
            }
        }
}
