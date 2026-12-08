package com.example.data.live

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import org.json.JSONObject

/** Saves the full JSON backup on TurfBox Live under a private 12-char code. Calls are blocking: use Dispatchers.IO. */
object CloudBackup {
    private const val PREFS = "turfbox_cloud"
    private const val KEY_CODE = "backup_code"

    /** This phone's backup code, made once and reused so each upload replaces the last one. */
    fun code(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_CODE, null)?.let { return it }
        val rnd = SecureRandom()
        val alphabet = "abcdefghjkmnpqrstuvwxyz23456789" // no 0/o/1/l/i: easy to read aloud
        val code = (1..12).map { alphabet[rnd.nextInt(alphabet.length)] }.joinToString("")
        prefs.edit().putString(KEY_CODE, code).apply()
        return code
    }

    fun upload(code: String, json: String): Result<Unit> = runCatching {
        val conn = open(code)
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(JSONObject().put("data", json).toString().toByteArray(Charsets.UTF_8)) }
            when (conn.responseCode) {
                200 -> Unit
                413 -> error("Backup is too big for cloud (limit about 900 KB).")
                else -> error("Upload failed (${conn.responseCode}).")
            }
        } finally {
            conn.disconnect()
        }
    }

    fun download(code: String): Result<String> = runCatching {
        val conn = open(normalize(code))
        try {
            when (conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().use { it.readText() }
                404 -> error("No backup found for that code.")
                else -> error("Download failed (${conn.responseCode}).")
            }
        } finally {
            conn.disconnect()
        }
    }

    fun normalize(code: String): String = code.lowercase().filter { it.isLetterOrDigit() }

    private fun open(code: String): HttpURLConnection =
        (URL("${CloudLivePublisher.BASE_URL}/api/backup/$code").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
        }
}
