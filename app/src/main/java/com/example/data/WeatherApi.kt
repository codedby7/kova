package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class OpenMeteoForecastResponse(
    val current: OpenMeteoCurrent? = null,
)

data class OpenMeteoCurrent(
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "is_day") val isDay: Int? = null,
)

data class OpenMeteoGeocodingResponse(
    val results: List<OpenMeteoCityResult>? = null,
)

data class OpenMeteoCityResult(
    val name: String,
    val country: String? = null,
    val admin1: String? = null,
    val latitude: Double,
    val longitude: Double,
)

interface OpenMeteoForecastService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code,is_day",
        @Query("timezone") timezone: String = "auto",
    ): OpenMeteoForecastResponse
}

interface OpenMeteoGeocodingService {
    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") query: String,
        @Query("count") count: Int = 6,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json",
    ): OpenMeteoGeocodingResponse
}

class WeatherRepository {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastService = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastService::class.java)

    private val geocodingApi: OpenMeteoGeocodingService = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingService::class.java)

    suspend fun fetchWeather(cityName: String, latitude: Double, longitude: Double): Result<WeatherInfo> =
        runCatching {
            val response = forecastApi.getCurrentWeather(latitude = latitude, longitude = longitude)
            val current = response.current ?: error("Empty forecast")
            val temp = current.temperature2m?.toInt() ?: error("Missing temperature")
            val code = current.weatherCode ?: 0
            val isDay = (current.isDay ?: 1) == 1
            WeatherInfo(
                cityName = cityName,
                temperatureC = temp,
                condition = mapWmoCode(code, isDay),
                isLoading = false,
                hasData = true,
                errorMessage = null,
            )
        }

    suspend fun searchCities(query: String): Result<List<CityLocation>> = runCatching {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@runCatching emptyList()
        val results = geocodingApi.searchCities(trimmed).results.orEmpty()
        results.map { item ->
            val regionParts = listOfNotNull(item.admin1, item.country).filter { it.isNotBlank() }
            CityLocation(
                name = item.name,
                region = regionParts.joinToString(", "),
                latitude = item.latitude,
                longitude = item.longitude,
            )
        }
    }

    private fun mapWmoCode(code: Int, isDay: Boolean): WeatherCondition = when (code) {
        0 -> if (isDay) WeatherCondition.CLEAR_DAY else WeatherCondition.CLEAR_NIGHT
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.STORM
        else -> if (isDay) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLEAR_NIGHT
    }
}
