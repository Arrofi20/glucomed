package com.group2.glucomed.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "glucomed_session_prefs")

class PreferensiSesiDataStore(private val context: Context) {
    companion object {
        val KEY_AKUN_ID = longPreferencesKey("akun_id_aktif")
        val KEY_PERAN_AKTIF = stringPreferencesKey("peran_aktif")
        val KEY_LAYAR_TERKUNCI = booleanPreferencesKey("layar_terkunci")
        val KEY_VERSI_ATURAN_LOKAL = stringPreferencesKey("versi_aturan_lokal")
        val KEY_GLINID_AKTIF = booleanPreferencesKey("glinid_aktif")
        val KEY_VERSI_DITUNDA = stringPreferencesKey("versi_ditunda")
    }

    val sesiFlow: Flow<SesiPreferensi> = context.dataStore.data.map { pref ->
        SesiPreferensi(
            akunId = pref[KEY_AKUN_ID],
            peran = pref[KEY_PERAN_AKTIF],
            layarTerkunci = pref[KEY_LAYAR_TERKUNCI] ?: false,
            versiAturanLokal = pref[KEY_VERSI_ATURAN_LOKAL] ?: "v1.0.0",
            glinidAktif = pref[KEY_GLINID_AKTIF] ?: false,
            versiDitunda = pref[KEY_VERSI_DITUNDA]
        )
    }

    suspend fun simpanSesiLogin(akunId: Long, peran: String) {
        context.dataStore.edit {
            it[KEY_AKUN_ID] = akunId
            it[KEY_PERAN_AKTIF] = peran
            it[KEY_LAYAR_TERKUNCI] = false
        }
    }

    suspend fun setLayarTerkunci(terkunci: Boolean) {
        context.dataStore.edit { it[KEY_LAYAR_TERKUNCI] = terkunci }
    }

    suspend fun simpanVersiAturanLokal(versi: String, glinidAktif: Boolean) {
        context.dataStore.edit {
            it[KEY_VERSI_ATURAN_LOKAL] = versi
            it[KEY_GLINID_AKTIF] = glinidAktif
        }
    }

    suspend fun setVersiDitunda(versi: String?) {
        context.dataStore.edit {
            if (versi == null) it.remove(KEY_VERSI_DITUNDA) else it[KEY_VERSI_DITUNDA] = versi
        }
    }

    suspend fun hapusSesi() {
        context.dataStore.edit { it.clear() }
    }
}

data class SesiPreferensi(
    val akunId: Long?,
    val peran: String?,
    val layarTerkunci: Boolean,
    val versiAturanLokal: String,
    val glinidAktif: Boolean,
    val versiDitunda: String?
)
