package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenSkyResponseDto(
    @Json(name = "time") val time: Long? = null,
    @Json(name = "states") val states: List<List<Any?>>? = null
)
