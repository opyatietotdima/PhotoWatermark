package com.example.photowatermark.domain

/**
 * Репозиторий для получения текстового адреса по географическим координатам.
 */
interface AddressRepository {
    /**
     * Возвращает человекочитаемый адрес по координатам [latitude] и [longitude].
     *
     * @return Текст адреса или `null`, если геокодирование недоступно или произошла ошибка.
     */
    suspend fun getAddress(latitude: Double, longitude: Double): String?
}
