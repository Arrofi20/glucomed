package com.group2.glucomed.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.group2.glucomed.data.local.dao.*
import com.group2.glucomed.data.local.entity.*

@Database(
    entities = [
        Akun::class,
        Pasien::class,
        Kunjungan::class,
        AturanTarget::class,
        AturanPeringatan::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GlucoMedDatabase : RoomDatabase() {
    abstract fun akunDao(): AkunDao
    abstract fun pasienDao(): PasienDao
    abstract fun kunjunganDao(): KunjunganDao
    abstract fun aturanDao(): AturanDao

    companion object {
        @Volatile
        private var INSTANCE: GlucoMedDatabase? = null

        fun getInstance(context: Context): GlucoMedDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GlucoMedDatabase::class.java,
                    "glucomed_local_secure.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
