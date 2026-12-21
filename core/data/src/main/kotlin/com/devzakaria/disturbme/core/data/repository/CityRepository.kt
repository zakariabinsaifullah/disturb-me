package com.devzakaria.disturbme.core.data.repository

import android.content.Context
import com.devzakaria.disturbme.core.common.Dispatcher
import com.devzakaria.disturbme.core.common.DmDispatcher
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.CityIndex
import com.devzakaria.disturbme.core.model.PlaceKind
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** The offline place list (assets/cities.json): 64 districts, 495 upazilas, world cities. Loaded once. */
interface CityRepository {
    suspend fun index(): CityIndex
}

@Singleton
internal class AssetCityRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(DmDispatcher.IO) private val io: CoroutineDispatcher,
) : CityRepository {
    private val mutex = Mutex()
    private var cached: CityIndex? = null

    override suspend fun index(): CityIndex = mutex.withLock {
        cached ?: withContext(io) {
            val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
            CityIndex(parseCities(text))
        }.also { cached = it }
    }

    private companion object {
        const val ASSET = "cities.json"
    }
}

@Serializable
private data class CityRecord(
    val id: String,
    val en: String,
    val bn: String,
    val cc: String,
    val lat: Double,
    val lon: Double,
    val kind: String,
    @SerialName("pen") val parentEnglish: String? = null,
    @SerialName("pbn") val parentBangla: String? = null,
)

internal fun parseCities(json: String): List<City> =
    Json { ignoreUnknownKeys = true }.decodeFromString(ListSerializer(CityRecord.serializer()), json).map {
        City(
            id = it.id,
            english = it.en,
            bangla = it.bn,
            countryCode = it.cc,
            latitude = it.lat,
            longitude = it.lon,
            kind = when (it.kind) {
                "d" -> PlaceKind.DISTRICT
                "u" -> PlaceKind.UPAZILA
                else -> PlaceKind.WORLD
            },
            parentEnglish = it.parentEnglish,
            parentBangla = it.parentBangla,
        )
    }
