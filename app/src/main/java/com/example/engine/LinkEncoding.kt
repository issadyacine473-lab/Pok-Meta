package com.example.engine

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
object LinkEncoding {
    fun encode(raw: String): String = Base64.UrlSafe.encode(raw.encodeToByteArray())
    fun decode(raw: String) = Base64.UrlSafe.decode(raw).decodeToString(throwOnInvalidSequence=true)
}
