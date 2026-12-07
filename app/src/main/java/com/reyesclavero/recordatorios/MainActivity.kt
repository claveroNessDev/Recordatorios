package com.reyesclavero.recordatorios

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.reyesclavero.recordatorios.di.ContenedorApp
import com.reyesclavero.recordatorios.domain.model.PreferenciasUsuario
import com.reyesclavero.recordatorios.domain.model.Tema
import com.reyesclavero.recordatorios.navigation.AppNavigation
import com.reyesclavero.recordatorios.ui.theme.RecordatoriosTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // Recibe la respuesta del usuario al diálogo del permiso
    private val solicitudRedLocal = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        // Si lo acepta, se envían de inmediato los cambios que quedaron pendientes
        if (concedido) {
            lifecycleScope.launch { ContenedorApp.repositorio.sincronizar() }
        }
        // Si lo rechaza, la app sigue funcionando con los datos locales (local-first)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pedirPermisoRedLocalSiFalta()

        setContent {
            val preferencias by ContenedorApp.preferencias.preferencias
                .collectAsStateWithLifecycle(initialValue = PreferenciasUsuario())

            val temaOscuro = when (preferencias.tema) {
                Tema.SISTEMA -> isSystemInDarkTheme()
                Tema.CLARO -> false
                Tema.OSCURO -> true
            }

            RecordatoriosTheme(darkTheme = temaOscuro) {
                AppNavigation()
            }
        }
    }

    // Android 17 (API 37) bloquea por defecto el acceso a la red local, como 10.0.2.2.
    // En versiones anteriores el permiso no existe, así que no se pide.
    private fun pedirPermisoRedLocalSiFalta() {
        if (Build.VERSION.SDK_INT < 37) return
        val yaConcedido = ContextCompat.checkSelfPermission(this, PERMISO_RED_LOCAL) ==
                PackageManager.PERMISSION_GRANTED
        if (!yaConcedido) solicitudRedLocal.launch(PERMISO_RED_LOCAL)
    }

    private companion object {
        const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}


