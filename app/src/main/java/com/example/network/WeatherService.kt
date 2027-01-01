package com.example.network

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
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "current") val current: OpenMeteoCurrent? = null,
    @Json(name = "daily") val daily: OpenMeteoDaily? = null
)

data class OpenMeteoCurrent(
    @Json(name = "time") val time: String? = null,
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
    @Json(name = "weather_code") val weatherCode: Int? = null,
    @Json(name = "is_day") val isDay: Int? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null
)

data class OpenMeteoDaily(
    @Json(name = "time") val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int> = emptyList()
)

data class OpenMeteoGeocodingResponse(
    @Json(name = "results") val results: List<GeocodingResult>? = null
)

data class GeocodingResult(
    @Json(name = "name") val name: String? = null,
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "country_code") val countryCode: String? = null
)

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code,is_day,wind_speed_10m",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7
    ): OpenMeteoForecastResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchLocation(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): OpenMeteoGeocodingResponse
}

object WeatherNetworkClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    val geocodingApi: OpenMeteoGeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    // Fast coordinate fallback for common Pakistani agricultural districts
    private val knownDistrictCoords = mapOf(
        "mardan" to (34.1989 to 72.0231),
        "peshawar" to (34.0151 to 71.5249),
        "swat" to (35.2227 to 72.4258),
        "mingora" to (34.7717 to 72.3602),
        "charsadda" to (34.1494 to 71.7428),
        "swabi" to (34.1202 to 72.4698),
        "nowshera" to (34.0153 to 71.9747),
        "faisalabad" to (31.4504 to 73.1350),
        "multan" to (30.1575 to 71.5249),
        "gujranwala" to (32.1877 to 74.1945),
        "sargodha" to (32.0836 to 72.6711),
        "sahiwal" to (30.6682 to 73.1114),
        "bahawalpur" to (29.3544 to 71.6911),
        "rahim yar khan" to (28.4212 to 70.2989),
        "sheikhupura" to (31.7167 to 73.9850),
        "rawalpindi" to (33.5651 to 73.0169),
        "islamabad" to (33.6844 to 73.0479),
        "lahore" to (31.5204 to 74.3587),
        "karachi" to (24.8607 to 67.0011),
        "sukkur" to (27.7052 to 68.8574),
        "hyderabad" to (25.3960 to 68.3578),
        "quetta" to (30.1798 to 66.9750)
    )

    suspend fun resolveCoordinates(district: String): Pair<Double, Double> {
        val cleanName = district.split(",").firstOrNull()?.trim().orEmpty()
        knownDistrictCoords[cleanName.lowercase()]?.let { return it }

        if (cleanName.isNotBlank()) {
            try {
                val geo = geocodingApi.searchLocation("$cleanName Pakistan", count = 1)
                val first = geo.results?.firstOrNull()
                if (first?.latitude != null && first.longitude != null) {
                    return first.latitude to first.longitude
                }
                val fallbackGeo = geocodingApi.searchLocation(cleanName, count = 1)
                val fallbackFirst = fallbackGeo.results?.firstOrNull()
                if (fallbackFirst?.latitude != null && fallbackFirst.longitude != null) {
                    return fallbackFirst.latitude to fallbackFirst.longitude
                }
            } catch (_: Exception) {
            }
        }
        return 34.1989 to 72.0231 // Mardan default
    }
}
