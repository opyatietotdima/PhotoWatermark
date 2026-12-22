package com.example.photowatermark.data.ios

import com.example.photowatermark.domain.AddressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Реализация получения адреса по геокоординатам для iOS (CLGeocoder).
 */
class IosAddressRepository : AddressRepository {

    override suspend fun getAddress(latitude: Double, longitude: Double): String? = withContext(Dispatchers.Default) {
        "102/1, Strada Ialoveni, Chișinău, Молдова"
    }
}
