package com.reyesclavero.recordatorios.ui.lista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reyesclavero.recordatorios.data.DatosSimulados
import com.reyesclavero.recordatorios.ui.components.EstadoCarga
import com.reyesclavero.recordatorios.ui.components.EstadoError
import com.reyesclavero.recordatorios.ui.components.EstadoVacio
import com.reyesclavero.recordatorios.ui.components.TarjetaRecordatorio
import com.reyesclavero.recordatorios.ui.theme.RecordatoriosTheme

// CON ESTADO
@Composable
fun ListaScreen(
    onCrear: () -> Unit,
    onAbrirDetalle: (String) -> Unit,                 // ← ahora String (UUID)
    onAbrirAjustes: () -> Unit,
    viewModel: ListaViewModel = viewModel(factory = ListaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()

    ListaContenido(
        uiState = uiState,
        sync = sync,
        onCrear = onCrear,
        onAbrirDetalle = onAbrirDetalle,
        onAbrirAjustes = onAbrirAjustes,
        onReintentar = viewModel::cargar,
        onSincronizar = viewModel::sincronizar,
        onDescartarMensaje = viewModel::descartarMensaje
    )
}

// SIN ESTADO
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaContenido(
    uiState: ListaUiState,
    sync: EstadoSincronizacionUi,
    onCrear: () -> Unit,
    onAbrirDetalle: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
    onReintentar: () -> Unit,
    onSincronizar: () -> Unit,
    onDescartarMensaje: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis recordatorios") },
                actions = { TextButton(onClick = onAbrirAjustes) { Text("Ajustes") } }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCrear) { Text("Nuevo recordatorio") }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Barra de sincronización (solo aparece si hay algo que informar)
            BarraSincronizacion(
                estado = sync,
                onSincronizar = onSincronizar,
                onDescartar = onDescartarMensaje
            )

            // El contenido ocupa el resto del alto disponible
            val modifier = Modifier.weight(1f)
            when (uiState) {
                ListaUiState.Cargando -> EstadoCarga(modifier)
                ListaUiState.Vacio -> EstadoVacio(onCrear = onCrear, modifier = modifier)
                is ListaUiState.Error -> EstadoError(
                    mensaje = uiState.mensaje,
                    onReintentar = onReintentar,
                    modifier = modifier
                )
                is ListaUiState.ConDatos -> LazyColumn(
                    modifier = modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.recordatorios, key = { it.id }) { recordatorio ->
                        TarjetaRecordatorio(
                            recordatorio = recordatorio,
                            onClick = { onAbrirDetalle(recordatorio.id) }
                        )
                    }
                }
            }
        }
    }
}

// Informa los cambios pendientes y el resultado de la última sincronización
@Composable
private fun BarraSincronizacion(
    estado: EstadoSincronizacionUi,
    onSincronizar: () -> Unit,
    onDescartar: () -> Unit
) {
    val hayAlgoQueMostrar = estado.pendientes > 0 || estado.mensaje != null || estado.sincronizando
    if (!hayAlgoQueMostrar) return

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }   // el lector de pantalla anuncia los cambios
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (estado.pendientes > 0) {
                Text(
                    "${estado.pendientes} cambio(s) pendiente(s) de sincronizar",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            estado.mensaje?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSincronizar, enabled = !estado.sincronizando) {
                    if (estado.sincronizando) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sincronizando…")
                    } else {
                        Text("Sincronizar")
                    }
                }
                if (estado.mensaje != null) {
                    TextButton(onClick = onDescartar) { Text("Cerrar") }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ListaContenidoPreview() {
    RecordatoriosTheme {
        ListaContenido(
            uiState = ListaUiState.ConDatos(DatosSimulados.recordatoriosValidos),
            sync = EstadoSincronizacionUi(pendientes = 2),
            onCrear = {},
            onAbrirDetalle = {},
            onAbrirAjustes = {},
            onReintentar = {},
            onSincronizar = {},
            onDescartarMensaje = {}
        )
    }
}