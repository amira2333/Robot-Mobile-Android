package com.example.mecanumcontrol

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI
import kotlin.math.sin
import kotlin.math.cos

class MainActivity : AppCompatActivity() {

    private lateinit var etIp: EditText
    private lateinit var etX: EditText
    private lateinit var etY: EditText
    private lateinit var etYaw: EditText

    private lateinit var btnConnect: Button
    private lateinit var btnPoste1: Button
    private lateinit var btnPoste2: Button
    private lateinit var btnPoste3: Button
    private lateinit var btnPoste4: Button
    private lateinit var btnPoste5: Button
    private lateinit var btnSortie: Button
    private lateinit var btnSendGoal: Button
    private lateinit var btnCancel: Button
    private lateinit var btnConfig: Button
    private lateinit var tvStatus: TextView

    private var webSocket: WebSocketClient? = null
    private var isConnected = false

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val destinations = mapOf(
        "poste1" to Triple(-1.80, 1.60, 180.0),
        "poste2" to Triple(0.00, 1.60, 180.0),
        "poste3" to Triple(1.80, 1.60, 180.0),
        "poste4" to Triple(-1.80, 1.10, 90.0),
        "poste5" to Triple(1.80, 0.50, -90.0),
        "sortie" to Triple(0.00, -2.50, -90.0)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialisation
        etIp = findViewById(R.id.et_ip)
        etX = findViewById(R.id.et_x)
        etY = findViewById(R.id.et_y)
        etYaw = findViewById(R.id.et_yaw)

        btnConnect = findViewById(R.id.btn_connect)
        btnPoste1 = findViewById(R.id.btn_poste1)
        btnPoste2 = findViewById(R.id.btn_poste2)
        btnPoste3 = findViewById(R.id.btn_poste3)
        btnPoste4 = findViewById(R.id.btn_poste4)
        btnPoste5 = findViewById(R.id.btn_poste5)
        btnSortie = findViewById(R.id.btn_sortie)
        btnSendGoal = findViewById(R.id.btn_send_goal)
        btnCancel = findViewById(R.id.btn_cancel)
        btnConfig = findViewById(R.id.btn_config)
        tvStatus = findViewById(R.id.tv_status)

        // Boutons
        btnConnect.setOnClickListener { toggleConnection() }
        btnPoste1.setOnClickListener { navigateTo("poste1", "Poste 1") }
        btnPoste2.setOnClickListener { navigateTo("poste2", "Poste 2") }
        btnPoste3.setOnClickListener { navigateTo("poste3", "Poste 3") }
        btnPoste4.setOnClickListener { navigateTo("poste4", "Poste 4") }
        btnPoste5.setOnClickListener { navigateTo("poste5", "Poste 5") }
        btnSortie.setOnClickListener { navigateTo("sortie", "Sortie") }

        btnSendGoal.setOnClickListener {
            val x = etX.text.toString().toDoubleOrNull() ?: 0.0
            val y = etY.text.toString().toDoubleOrNull() ?: 0.0
            val yaw = etYaw.text.toString().toDoubleOrNull() ?: 0.0
            sendGoal(x, y, yaw, "Manuel")
        }

        btnCancel.setOnClickListener { cancelGoal() }
        btnConfig.setOnClickListener {
            startActivity(Intent(this, ConfigActivity::class.java))
        }
    }

    private fun navigateTo(key: String, label: String) {
        if (!isConnected) {
            tvStatus.text = "❌ Connectez-vous d'abord !"
            return
        }
        val dest = destinations[key] ?: return
        sendGoal(dest.first, dest.second, dest.third, label)
    }

    private fun toggleConnection() {
        val ip = etIp.text.toString().trim()
        if (ip.isEmpty()) {
            tvStatus.text = "❌ Entrez une IP valide"
            return
        }

        if (isConnected) {
            webSocket?.close()
            return
        }

        tvStatus.text = "🔄 Connexion en cours..."

        scope.launch {
            try {
                val uri = URI("ws://$ip:9090")
                webSocket = object : WebSocketClient(uri) {
                    override fun onOpen(handshakedata: ServerHandshake?) {
                        runOnUiThread {
                            isConnected = true
                            tvStatus.text = "✅ Connecté à $ip:9090"
                            btnConnect.text = "Déconnecter"
                        }
                    }

                    override fun onMessage(message: String?) {}

                    override fun onClose(code: Int, reason: String?, remote: Boolean) {
                        runOnUiThread {
                            isConnected = false
                            tvStatus.text = "❌ Déconnecté"
                            btnConnect.text = "Se Connecter"
                        }
                    }

                    override fun onError(ex: Exception?) {
                        runOnUiThread {
                            tvStatus.text = "❌ Erreur: ${ex?.message}"
                        }
                    }
                }
                webSocket?.connect()
            } catch (e: Exception) {
                runOnUiThread {
                    tvStatus.text = "❌ Impossible de se connecter"
                }
            }
        }
    }

    private fun sendGoal(x: Double, y: Double, yawDeg: Double, label: String) {
        if (!isConnected || webSocket == null) {
            tvStatus.text = "❌ Non connecté"
            return
        }

        val yawRad = Math.toRadians(yawDeg)
        val qz = sin(yawRad / 2.0)
        val qw = cos(yawRad / 2.0)

        val msg = JSONObject().apply {
            put("op", "publish")
            put("topic", "/goal_pose")
            put("msg", JSONObject().apply {
                put("header", JSONObject().apply { put("frame_id", "map") })
                put("pose", JSONObject().apply {
                    put("position", JSONObject().apply {
                        put("x", x)
                        put("y", y)
                        put("z", 0.0)
                    })
                    put("orientation", JSONObject().apply {
                        put("x", 0.0)
                        put("y", 0.0)
                        put("z", qz)
                        put("w", qw)
                    })
                })
            })
        }

        webSocket?.send(msg.toString())

        runOnUiThread {
            tvStatus.text = "▶ Goal envoyé → $label"
        }
    }

    private fun cancelGoal() {
        if (!isConnected || webSocket == null) {
            tvStatus.text = "❌ Non connecté"
            return
        }

        val msg = JSONObject().apply {
            put("op", "call_service")
            put("service", "/navigate_to_pose/_action/cancel_goal")
        }

        webSocket?.send(msg.toString())

        runOnUiThread {
            tvStatus.text = "⛔ Goal annulé"
        }
    }

    override fun onDestroy() {
        webSocket?.close()
        scope.cancel()
        super.onDestroy()
    }
}