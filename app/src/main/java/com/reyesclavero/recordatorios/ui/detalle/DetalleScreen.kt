package com.reyesclavero.recordatorios.ui.detalle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reyesclavero.recordatorios.domain.model.EstadoRecordatorio
import com.reyesclavero.recordatorios.domain.model.EstadoSync
import com.reyesclavero.recordatorios.ui.components.EstadoCarga
import com.reyesclavero.recordatorios.ui.components.colorDeCategoria
import com.reyesclavero.recordatorios.ui.components.textoEstado
import java.time.format.DateTimeFormatter

private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")

// CON ESTADO
@Composable
fun DetalleScreen(
    recordatorioId: String,                               // ← ahora String (UUID)
    onVolver: () -> Unit,
    viewModel: DetalleViewModel = viewModel(factory = DetalleViewModel.factory(recordatorioId))
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val eliminado by viewModel.eliminado.collectAsStateWithLifecycle()

    // Después de eliminar, vuelve al listado
    LaunchedEffect(eliminado) {
        if (eliminado) onVolver()
    }

    DetalleContenido(
        uiState = uiState,
        onVolver = onVolver,
        onCambiarCompletado = viewModel::cambiarCompletado,
        onEliminar = viewModel::eliminar
    )
}

// SIN ESTADO
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleContenido(
    uiState: DetalleUiState,
    onVolver: () -> Unit,
    onCambiarCompletado: (Boolean) -> Unit,
    onEliminar: () -> Unit
) {
    // Estado de la interfaz (no de los datos): ¿se muestra el diálogo de confirmación?
    var confirmarEliminacion by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)

        when (uiState) {
            DetalleUiState.Cargando -> EstadoCarga(modifier)

            DetalleUiState.NoEncontrado -> Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No encontramos este recordatorio", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onVolver) { Text("Volver al listado") }
            }

            is DetalleUiState.Encontrado -> {
                val recordatorio = uiState.recordatorio
                val completado = recordatorio.estado is EstadoRecordatorio.Completado

                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(recordatorio.titulo, style = MaterialTheme.typography.headlineSmall)

                    FilaDetalle("Categoría") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(colorDeCategoria(recordatorio.categoria), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(recordatorio.categoria.nombre)
                        }
                    }
                    FilaDetalle("Prioridad") { Text(recordatorio.prioridad.etiqueta) }
                    FilaDetalle("Estado") { Text(textoEstado(recordatorio.estado)) }
                    FilaDetalle("Descripción") { Text(recordatorio.descripcion ?: "Sin descripción") }
                    FilaDetalle("Fecha límite") {
                        Text(recordatorio.fechaLimite?.format(formatoFecha) ?: "Sin fecha límite")
                    }
                    recordatorio.ubicacion?.let { ubicacion ->
                        FilaDetalle("Ubicación") { Text(ubicacion) }
                    }
                    FilaDetalle("Sincronización") { Text(textoSync(recordatorio.estadoSync)) }

                    // ---- ACCIONES ----
                    Button(
                        onClick = { onCambiarCompletado(!completado) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (completado) "Reabrir recordatorio" else "Marcar como completado")
                    }
                    OutlinedButton(
                        onClick = { confirmarEliminacion = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Eliminar")
                    }
                }
            }
        }
    }

    // Confirmación antes de una acción destructiva
    if (confirmarEliminacion) {
        AlertDialog(
            onDismissRequest = { confirmarEliminacion = false },
            title = { Text("¿Eliminar recordatorio?") },
            text = { Text("Se eliminará de este teléfono y, al sincronizar, también del servidor.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminacion = false
                    onEliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminacion = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun textoSync(estado: EstadoSync): String = when (estado) {
    EstadoSync.SINCRONIZADO -> "✓ Sincronizado con el servidor"
    EstadoSync.PENDIENTE -> "⏳ Pendiente de enviar"
    EstadoSync.PENDIENTE_ELIMINAR -> "⏳ Pendiente de eliminar"
    EstadoSync.ERROR -> "⚠ El servidor rechazó este cambio"
}

// Etiqueta + valor; mergeDescendants hace que el lector de pantalla los lea juntos
@Composable
private fun FilaDetalle(etiqueta: String, contenido: @Composable () -> Unit) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            etiqueta,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        contenido()
    }
}