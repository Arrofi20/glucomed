package com.group2.glucomed.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.group2.glucomed.domain.model.PeranAkun
import com.group2.glucomed.ui.screens.*
import com.group2.glucomed.ui.viewmodel.*

@Composable
fun GlucoMedNavHost(
    authVm: AutentikasiViewModel,
    pasienVm: PasienViewModel,
    pakarVm: PakarViewModel,
    pengaturanVm: PengaturanViewModel,
    startDestination: String = "login"
) {
    val navController = rememberNavController()
    val authState by authVm.uiState.collectAsState()
    val pasienState by pasienVm.uiState.collectAsState()
    val pengaturanState by pengaturanVm.uiState.collectAsState()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("login") {
            LayarLogin(
                viewModel = authVm,
                pengaturanVm = pengaturanVm,
                onKeRegistrasi = { navController.navigate("registrasi") },
                onKeLupaSandi = { navController.navigate("lupa_kata_sandi") },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("registrasi") {
            LayarRegistrasi(
                viewModel = authVm,
                onKembali = { navController.popBackStack() },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("buka_kunci_pin") {
            LayarBukaKunciPin(
                viewModel = authVm,
                onKeLupaSandi = { navController.navigate("lupa_kata_sandi") },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo("buka_kunci_pin") { inclusive = true }
                    }
                }
            )
        }
        composable("lupa_kata_sandi") {
            LayarLupaKataSandi(
                viewModel = authVm,
                onKembali = { navController.popBackStack() },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable("beranda_dokter") {
            if (authState.akunAktif?.role == PeranAkun.PAKAR.name) {
                LaunchedEffect(Unit) { navController.navigate("beranda_pakar") }
            } else {
                LayarBerandaDokter(
                    dokter = authState.akunAktif,
                    pasienVm = pasienVm,
                    pengaturanVm = pengaturanVm,
                    onKeDaftarPasien = { navController.navigate("daftar_pasien") },
                    onKeLihatAturan = { navController.navigate("kelola_aturan") },
                    onKePengaturan = { navController.navigate("pengaturan") },
                    onKunciPin = {
                        authVm.kunciLayar()
                        navController.navigate("buka_kunci_pin") {
                            popUpTo("beranda_dokter") { inclusive = true }
                        }
                    }
                )
            }
        }
        composable("beranda_pakar") {
            LayarBerandaPakar(
                pakar = authState.akunAktif,
                pakarVm = pakarVm,
                pengaturanVm = pengaturanVm,
                onKeKelolaAturan = { navController.navigate("kelola_aturan") },
                onKePengaturan = { navController.navigate("pengaturan") },
                onKunciPin = {
                    authVm.kunciLayar()
                    navController.navigate("buka_kunci_pin") {
                        popUpTo("beranda_pakar") { inclusive = true }
                    }
                }
            )
        }
        composable("daftar_pasien") {
            val dokterId = authState.akunAktif?.id ?: 0L
            LaunchedEffect(dokterId, pengaturanState.glinidAktif) {
                if (dokterId > 0L) {
                    pasienVm.muatDaftarPasienDokter(dokterId, pengaturanState.glinidAktif)
                }
            }
            if (authState.akunAktif?.role != PeranAkun.PAKAR.name) {
                LayarDaftarPasien(
                    kartuPasienList = pasienState.daftarKartuPasien,
                    onPilihPasien = { id -> navController.navigate("ringkasan_pasien/$id") },
                    onTambahPasien = { navController.navigate("form_pasien") },
                    onKePengaturan = { navController.navigate("pengaturan") },
                    onKembali = {
                        navController.navigate("beranda_dokter") {
                            popUpTo("beranda_dokter") { inclusive = true }
                        }
                    }
                )
            }
        }
        composable(
            route = "form_pasien?idPasien={idPasien}",
            arguments = listOf(navArgument("idPasien") { type = NavType.LongType; defaultValue = -1L })
        ) { backStack ->
            val idArg = backStack.arguments?.getLong("idPasien")?.takeIf { it > 0L }
            LayarFormPasien(
                dokterId = authState.akunAktif?.id ?: 1L,
                idPasienEdit = idArg,
                glinidAktif = pengaturanState.glinidAktif,
                viewModel = pasienVm,
                onKembali = { navController.popBackStack() },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo("daftar_pasien")
                    }
                }
            )
        }
        composable(
            route = "ringkasan_pasien/{idPasien}",
            arguments = listOf(navArgument("idPasien") { type = NavType.LongType })
        ) { backStack ->
            val idPasien = backStack.arguments?.getLong("idPasien") ?: return@composable
            LayarRingkasanPasien(
                pasienId = idPasien,
                dokter = authState.akunAktif,
                versiAturan = pengaturanState.versiAturanLokal,
                glinidAktif = pengaturanState.glinidAktif,
                viewModel = pasienVm,
                onTambahKunjungan = { navController.navigate("form_kunjungan/$idPasien") },
                onUbahPasien = { navController.navigate("form_pasien?idPasien=$idPasien") },
                onKembali = {
                    navController.navigate("daftar_pasien") {
                        popUpTo("daftar_pasien") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "form_kunjungan/{idPasien}",
            arguments = listOf(navArgument("idPasien") { type = NavType.LongType })
        ) { backStack ->
            val idPasien = backStack.arguments?.getLong("idPasien") ?: return@composable
            LayarFormKunjungan(
                pasienId = idPasien,
                glinidAktif = pengaturanState.glinidAktif,
                viewModel = pasienVm,
                onKembali = { navController.popBackStack() },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo("ringkasan_pasien/$idPasien") { inclusive = true }
                    }
                }
            )
        }
        composable("kelola_aturan") {
            val isPakar = authState.akunAktif?.role == PeranAkun.PAKAR.name
            LayarKelolaAturan(
                isPakar = isPakar,
                viewModel = pakarVm,
                onKembali = {
                    pengaturanVm.muatStatusLokal()
                    navController.popBackStack()
                }
            )
        }
        composable("pengaturan") {
            LayarPengaturan(
                authVm = authVm,
                pengaturanVm = pengaturanVm,
                onKunciPin = {
                    authVm.kunciLayar()
                    navController.navigate("buka_kunci_pin") {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onKeBeranda = {
                    val tujuan = if (authState.akunAktif?.role == PeranAkun.PAKAR.name) "beranda_pakar" else "beranda_dokter"
                    navController.navigate(tujuan) {
                        popUpTo(tujuan) { inclusive = true }
                    }
                },
                onNavigasi = { rute ->
                    navController.navigate(rute) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
