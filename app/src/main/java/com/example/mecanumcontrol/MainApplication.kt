package com.example.mecanumcontrol

import android.app.Application
import org.java_websocket.client.WebSocketClient

/**
 * MainApplication — Singleton qui partage le WebSocket entre MainActivity
 * et PosteDetailActivity sans avoir à le recréer.
 *
 * Déclarer dans AndroidManifest.xml :
 *   android:name=".MainApplication"
 */
class MainApplication : Application() {

    companion object {
        /** WebSocket actif, null si non connecté */
        var webSocket: WebSocketClient? = null

        /** État de connexion */
        var isConnected: Boolean = false
    }
}