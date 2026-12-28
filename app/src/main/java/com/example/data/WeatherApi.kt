package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

internal fun mapWmoCodeToCondition(code: Int, isDay: Boolean): WeatherCondition = when (code) {
    0 -> if (isDay) WeatherCondition.CLEAR_DAY else WeatherCondition.CLEAR_NIGHT
    1, 2 -> WeatherCondition.PARTLY_CLOUDY
    3 -> WeatherCondition.CLOUDY
    45, 48 -> WeatherCondition.FOG
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN
    71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
    95, 96, 99 -> WeatherCondition.STORM
    else -> if (isDay) WeatherCondition.PARTLY_CLOUDY else WeatherCondition.CLEAR_NIGHT
}

data class OpenMeteoForecastResponse(
    val current: OpenMeteoCurrent? = null,
    val hourly: OpenMeteoHourly? = null,
    @Json(name = "utc_offset_seconds") val utcOffsetSeconds: Int? = null,
)

data class OpenMeteoHourly(
    val time: List<String>? = null,
    @Json(name = "temperature_2m") val temperature2m: List<Double?>? = null,
    @Json(name = "weather_code") val weatherCode: List<Int?>? = null,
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
        @Query("hourly") hourly: String = "temperature_2m,weather_code",
        @Query("forecast_days") forecastDays: Int = 7,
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

    suspend fun fetchForecast(cityName: String, latitude: Double, longitude: Double): Result<CachedWeatherForecast> =
        runCatching {
            val response = forecastApi.getCurrentWeather(latitude = latitude, longitude = longitude)
            val utcOffset = response.utcOffsetSeconds ?: 0
            val zone = ZoneOffset.ofTotalSeconds(utcOffset)
            val hourly = response.hourly
            val times = mutableListOf<Long>()
            val temps = mutableListOf<Double>()
            val codes = mutableListOf<Int>()
            val days = mutableListOf<Boolean>()
            val rawTimes = hourly?.time.orEmpty()
            val rawTemps = hourly?.temperature2m.orEmpty()
            val rawCodes = hourly?.weatherCode.orEmpty()
            for (i in rawTimes.indices) {
                val temp = rawTemps.getOrNull(i) ?: continue
                val parsed = runCatching { LocalDateTime.parse(rawTimes[i]) }.getOrNull() ?: continue
                times += parsed.toEpochSecond(zone) * 1000L
                temps += temp
                codes += rawCodes.getOrNull(i) ?: 0
                days += parsed.hour in 6..18
            }
            val current = response.current
            CachedWeatherForecast(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude,
                fetchedAtMillis = System.currentTimeMillis(),
                utcOffsetSeconds = utcOffset,
                timesMillis = times,
                temperaturesC = temps,
                weatherCodes = codes,
                isDay = days,
                currentTemperatureC = current?.temperature2m?.toInt(),
                currentWeatherCode = current?.weatherCode,
                currentIsDay = (current?.isDay ?: 1) == 1,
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

}
