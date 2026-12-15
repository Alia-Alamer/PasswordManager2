package com.example.passwordmanager2.data

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

data class StoredPasswordEntry(
    val id: String,
    val title: String,
    val username: String,
    val ciphertext: ByteArray,
    val iv: ByteArray
)

class PasswordStorage(context: Context) {

    private val prefs = context.getSharedPreferences("vault_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_ENTRIES = "entries_json"
    }

    fun getAllEntries(): List<StoredPasswordEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        val array = JSONArray(raw)
        val result = mutableListOf<StoredPasswordEntry>()

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                StoredPasswordEntry(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    username = obj.getString("username"),
                    ciphertext = Base64.decode(obj.getString("ciphertext"), Base64.NO_WRAP),
                    iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
                )
            )
        }
        return result
    }

    fun addEntry(entry: StoredPasswordEntry) {
        val current = getAllEntries().toMutableList()
        current.add(entry)
        saveAll(current)
    }

    fun deleteEntry(id: String) {
        val updated = getAllEntries().filterNot { it.id == id }
        saveAll(updated)
    }

    fun clearAll() {
        prefs.edit().remove(KEY_ENTRIES).apply()
    }

    private fun saveAll(entries: List<StoredPasswordEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("username", entry.username)
                put("ciphertext", Base64.encodeToString(entry.ciphertext, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(entry.iv, Base64.NO_WRAP))
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }
}