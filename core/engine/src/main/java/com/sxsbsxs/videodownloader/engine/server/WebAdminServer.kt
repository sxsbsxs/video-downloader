package com.sxsbsxs.videodownloader.engine.server

import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.http.content.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*

class WebAdminServer {
    fun start() {
        embeddedServer(Netty, port = 8080) {
            routing {
                staticFiles("/", java.io.File("/android_asset/web"))
                get("/api/status") { call.respondText("{\"status\":\"active\"}") }
            }
        }.start(wait = false)
    }
}
