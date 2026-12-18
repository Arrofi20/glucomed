package com.group2.glucomed

import android.app.Application
import com.group2.glucomed.data.local.GlucoMedDatabase
import com.group2.glucomed.data.local.PreferensiSesiDataStore
import com.group2.glucomed.data.repository.*

class GlucoMedApp : Application() {
    lateinit var database: GlucoMedDatabase
    lateinit var preferensi: PreferensiSesiDataStore
    lateinit var authRepo: AutentikasiRepository
    lateinit var pasienRepo: PasienRepository
    lateinit var aturanRepo: AturanRepository
    lateinit var cadanganRepo: CadanganRepository

    override fun onCreate() {
        super.onCreate()
        database = GlucoMedDatabase.getInstance(this)
        preferensi = PreferensiSesiDataStore(this)
        authRepo = LokalAutentikasiRepository(database.akunDao(), database.pasienDao(), database.kunjunganDao())
        pasienRepo = LokalPasienRepository(database.pasienDao(), database.kunjunganDao())
        aturanRepo = SinkronAturanRepository(database.aturanDao(), preferensi)
        cadanganRepo = LokalCadanganRepository(this, database.akunDao(), database.pasienDao(), database.kunjunganDao())
    }
}
