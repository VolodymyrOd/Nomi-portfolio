package com.nomi.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform