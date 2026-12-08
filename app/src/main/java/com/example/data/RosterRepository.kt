package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.RoleAllocation
import com.example.model.RosterPlayer
import org.json.JSONArray
import org.json.JSONObject

data class PersistedSetup(
    val roster: List<RosterPlayer>,
    val fixedNarratorId: String?,
    val roleAllocation: RoleAllocation,
    val caseNumber: Int
)

interface RosterStorage {
    fun loadSetup(): PersistedSetup
    fun saveRosterAndNarrator(roster: List<RosterPlayer>, fixedNarratorId: String?)
    fun saveRoleAllocation(allocation: RoleAllocation)
    fun saveCaseNumber(caseNumber: Int)
}

class RosterRepository(context: Context) : RosterStorage {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun loadSetup(): PersistedSetup {
        val rosterJson = prefs.getString(KEY_ROSTER_JSON, null)
        val roster = parseRoster(rosterJson)
        val savedNarratorId = prefs.getString(KEY_FIXED_NARRATOR_ID, null)
        val validNarratorId = savedNarratorId?.takeIf { id -> roster.any { it.id == id } }

        val allocation = RoleAllocation(
            mafia = prefs.getInt(KEY_ROLE_MAFIA, 1).coerceAtLeast(0),
            godfather = prefs.getInt(KEY_ROLE_GODFATHER, 0).coerceAtLeast(0),
            doctor = prefs.getInt(KEY_ROLE_DOCTOR, 1).coerceAtLeast(0),
            detective = prefs.getInt(KEY_ROLE_DETECTIVE, 1).coerceAtLeast(0),
            vigilante = prefs.getInt(KEY_ROLE_VIGILANTE, 0).coerceAtLeast(0),
            jester = prefs.getInt(KEY_ROLE_JESTER, 0).coerceAtLeast(0)
        )
        val caseNumber = prefs.getInt(KEY_CASE_NUMBER, 1954).coerceAtLeast(1954)

        return PersistedSetup(
            roster = roster,
            fixedNarratorId = validNarratorId,
            roleAllocation = allocation,
            caseNumber = caseNumber
        )
    }

    override fun saveRosterAndNarrator(roster: List<RosterPlayer>, fixedNarratorId: String?) {
        val array = JSONArray()
        roster.forEach { player ->
            val obj = JSONObject()
            obj.put("id", player.id)
            obj.put("name", player.name)
            array.put(obj)
        }
        prefs.edit()
            .putString(KEY_ROSTER_JSON, array.toString())
            .putString(KEY_FIXED_NARRATOR_ID, fixedNarratorId)
            .apply()
    }

    override fun saveRoleAllocation(allocation: RoleAllocation) {
        prefs.edit()
            .putInt(KEY_ROLE_MAFIA, allocation.mafia)
            .putInt(KEY_ROLE_GODFATHER, allocation.godfather)
            .putInt(KEY_ROLE_DOCTOR, allocation.doctor)
            .putInt(KEY_ROLE_DETECTIVE, allocation.detective)
            .putInt(KEY_ROLE_VIGILANTE, allocation.vigilante)
            .putInt(KEY_ROLE_JESTER, allocation.jester)
            .apply()
    }

    override fun saveCaseNumber(caseNumber: Int) {
        prefs.edit()
            .putInt(KEY_CASE_NUMBER, caseNumber)
            .apply()
    }

    private fun parseRoster(raw: String?): List<RosterPlayer> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        add(RosterPlayer(id = id, name = name))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "syndicate_dossier_prefs"
        private const val KEY_ROSTER_JSON = "roster_json"
        private const val KEY_FIXED_NARRATOR_ID = "fixed_narrator_id"
        private const val KEY_ROLE_MAFIA = "role_mafia"
        private const val KEY_ROLE_GODFATHER = "role_godfather"
        private const val KEY_ROLE_DOCTOR = "role_doctor"
        private const val KEY_ROLE_DETECTIVE = "role_detective"
        private const val KEY_ROLE_VIGILANTE = "role_vigilante"
        private const val KEY_ROLE_JESTER = "role_jester"
        private const val KEY_CASE_NUMBER = "case_number"
    }
}
