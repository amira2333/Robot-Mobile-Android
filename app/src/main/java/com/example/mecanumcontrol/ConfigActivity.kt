package com.example.mecanumcontrol

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.cos
import kotlin.math.sin

class ConfigActivity : AppCompatActivity() {

    companion object {
        // Nom unique des preferences — doit etre identique partout
        const val PREFS_NAME = "poste_config_v3"
        const val ROBOT_GAP  = 0.55f

        // Valeurs par defaut issues du world labo_final_ajuste.world
        val DEFAULTS = mapOf(
            "poste1_x"   to -1.80f,
            "poste1_y"   to  2.45f,
            "poste1_cap" to  180f,

            "poste2_x"   to  0.00f,
            "poste2_y"   to  2.45f,
            "poste2_cap" to  180f,

            "poste3_x"   to  1.80f,
            "poste3_y"   to  2.45f,
            "poste3_cap" to  180f,

            "poste4_x"   to -2.50f,
            "poste4_y"   to  1.10f,
            "poste4_cap" to  90f,

            "poste5_x"   to  2.45f,
            "poste5_y"   to  0.50f,
            "poste5_cap" to -90f,
        )

        fun getPref(ctx: Context, key: String): Float {
            return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getFloat(key, DEFAULTS[key] ?: 0f)
        }

        // Calcule la position d'arret du robot devant le poste
        // Le robot s'arrete a ROBOT_GAP metres devant le meuble
        fun robotStopPosition(ctx: Context, key: String): Triple<Double, Double, Double> {
            val px     = getPref(ctx, "${key}_x").toDouble()
            val py     = getPref(ctx, "${key}_y").toDouble()
            val cap    = getPref(ctx, "${key}_cap").toDouble()
            val capRad = Math.toRadians(cap)
            val rx     = px - ROBOT_GAP * cos(capRad)
            val ry     = py - ROBOT_GAP * sin(capRad)
            return Triple(rx, ry, cap)
        }
    }

    private lateinit var prefs: SharedPreferences

    private data class PosteFields(
        val etX      : EditText,
        val etY      : EditText,
        val etCap    : EditText,
        val tvPreview: TextView
    )

    private lateinit var fields: Map<String, PosteFields>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fields = mapOf(
            "poste1" to PosteFields(
                findViewById(R.id.et_p1_x),
                findViewById(R.id.et_p1_y),
                findViewById(R.id.et_p1_cap),
                findViewById(R.id.tv_p1_preview)
            ),
            "poste2" to PosteFields(
                findViewById(R.id.et_p2_x),
                findViewById(R.id.et_p2_y),
                findViewById(R.id.et_p2_cap),
                findViewById(R.id.tv_p2_preview)
            ),
            "poste3" to PosteFields(
                findViewById(R.id.et_p3_x),
                findViewById(R.id.et_p3_y),
                findViewById(R.id.et_p3_cap),
                findViewById(R.id.tv_p3_preview)
            ),
            "poste4" to PosteFields(
                findViewById(R.id.et_p4_x),
                findViewById(R.id.et_p4_y),
                findViewById(R.id.et_p4_cap),
                findViewById(R.id.tv_p4_preview)
            ),
            "poste5" to PosteFields(
                findViewById(R.id.et_p5_x),
                findViewById(R.id.et_p5_y),
                findViewById(R.id.et_p5_cap),
                findViewById(R.id.tv_p5_preview)
            )
        )

        loadValues()

        for ((key, f) in fields) {
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { updatePreview(key, f) }
            }
            f.etX.addTextChangedListener(watcher)
            f.etY.addTextChangedListener(watcher)
            f.etCap.addTextChangedListener(watcher)
        }

        findViewById<Button>(R.id.btn_save_config).setOnClickListener  { saveConfig() }
        findViewById<Button>(R.id.btn_reset_config).setOnClickListener { resetToDefaults() }
    }

    private fun loadValues() {
        for ((key, f) in fields) {
            f.etX.setText(getPref(this, "${key}_x").toString())
            f.etY.setText(getPref(this, "${key}_y").toString())
            f.etCap.setText(getPref(this, "${key}_cap").toString())
            updatePreview(key, f)
        }
    }

    private fun updatePreview(key: String, f: PosteFields) {
        val px  = f.etX.text.toString().toFloatOrNull()  ?: return
        val py  = f.etY.text.toString().toFloatOrNull()  ?: return
        val cap = f.etCap.text.toString().toFloatOrNull() ?: return

        val capRad = Math.toRadians(cap.toDouble())
        val rx = px - ROBOT_GAP * cos(capRad)
        val ry = py - ROBOT_GAP * sin(capRad)

        f.tvPreview.text = "Robot stops at  x=%.2f  y=%.2f  |  cap=%.0f".format(rx, ry, cap)
    }

    private fun saveConfig() {
        val editor = prefs.edit()
        var hasError = false

        for ((key, f) in fields) {
            val x   = f.etX.text.toString().toFloatOrNull()
            val y   = f.etY.text.toString().toFloatOrNull()
            val cap = f.etCap.text.toString().toFloatOrNull()

            if (x == null || y == null || cap == null) {
                Toast.makeText(this, "Invalid value in $key", Toast.LENGTH_SHORT).show()
                hasError = true
                continue
            }
            editor.putFloat("${key}_x",   x)
            editor.putFloat("${key}_y",   y)
            editor.putFloat("${key}_cap", cap)
        }

        if (!hasError) {
            editor.apply()
            Toast.makeText(this, "Configuration saved!", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun resetToDefaults() {
        val editor = prefs.edit()
        for ((key, value) in DEFAULTS) editor.putFloat(key, value)
        editor.apply()
        loadValues()
        Toast.makeText(this, "Default values restored", Toast.LENGTH_SHORT).show()
    }
}