package com.desarrollodroide.adventurelog.core.network.ktor

class HttpException(
    val code: Int,
    override val message: String,
    val detail: String? = null,
) : Exception(message)
