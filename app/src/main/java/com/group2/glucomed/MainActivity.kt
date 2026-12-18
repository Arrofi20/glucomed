package com.group2.glucomed

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.group2.glucomed.ui.navigation.GlucoMedNavHost
import com.group2.glucomed.ui.theme.GlucoMedTheme
import com.group2.glucomed.ui.viewmodel.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GlucoMedApp

        val authVm = AutentikasiViewModel(app.authRepo, app.preferensi)
        val pasienVm = PasienViewModel(app.pasienRepo, app.aturanRepo)
        val pakarVm = PakarViewModel(app.aturanRepo, app.preferensi)
        val pengaturanVm = PengaturanViewModel(app.aturanRepo, app.cadanganRepo, app.preferensi)

        lifecycleScope.launch {
            app.aturanRepo.inisialisasiAturanBawaanJikaKosong()
            pengaturanVm.muatStatusLokal()
        }

        setContent {
            var startDest by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                startDest = authVm.pulihkanSesiAwal()
            }

            GlucoMedTheme {
                startDest?.let { initialRoute ->
                    GlucoMedNavHost(
                        authVm = authVm,
                        pasienVm = pasienVm,
                        pakarVm = pakarVm,
                        pengaturanVm = pengaturanVm,
                        startDestination = initialRoute
                    )
                }
            }
        }
    }
}
