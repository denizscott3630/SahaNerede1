package com.example.sahanerede

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection

object WeatherApi {

    suspend fun getWeather(
        latitude: Double,
        longitude: Double,
        date: String,
        time: String
    ): WeatherInfo = withContext(Dispatchers.IO) {

        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$latitude" +
                    "&longitude=$longitude" +
                    "&hourly=temperature_2m,precipitation_probability,wind_speed_10m,weather_code" +
                    "&timezone=Europe%2FIstanbul" +
                    "&forecast_days=8"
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

            val hourly = JSONObject(response)
                .getJSONObject("hourly")

            val times = hourly.getJSONArray("time")

            val targetTime = "${date}T${time}"

            val index = (0 until times.length()).firstOrNull {
                times.getString(it) == targetTime
            } ?: error("Seçilen saat için tahmin bulunamadı.")

            WeatherInfo(
                temperature = hourly
                    .getJSONArray("temperature_2m")
                    .getDouble(index),

                rainProbability = hourly
                    .getJSONArray("precipitation_probability")
                    .getInt(index + 1),

                windSpeed = hourly
                    .getJSONArray("wind_speed_10m")
                    .getDouble(index),

                weatherCode = hourly
                    .getJSONArray("weather_code")
                    .getInt(index + 1)
            )
        } finally {
            connection.disconnect()
        }
    }
}