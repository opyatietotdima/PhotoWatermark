package com.example.photowatermark.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.photowatermark.domain.AddressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Реализация [AddressRepository] с использованием Android [Geocoder].
 */
class AndroidAddressRepository(
    private val context: Context
) : AddressRepository {

    override suspend fun getAddress(latitude: Double, longitude: Double): String? {
        return withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null

            val geocoder = Geocoder(context, Locale.getDefault())

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    val address = addresses.firstOrNull()
                                    continuation.resume(address?.formatAddress())
                                }

                                override fun onError(errorMessage: String?) {
                                    continuation.resume(null)
                                }
                            }
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    addresses?.firstOrNull()?.formatAddress()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun Address.formatAddress(): String {
        return getAddressLine(0) ?: buildString {
            thoroughfare?.let { append(it) }
            subThoroughfare?.let { append(", ").append(it) }
            locality?.let { append(", ").append(it) }
        }.ifEmpty { "$latitude, $longitude" }
    }
}
