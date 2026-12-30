package com.emm.drivetry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.ZoneId

@Composable
fun TryScreen(lab: Lab, onConnect: () -> Unit, onShare: () -> Unit) {
    val state: ConnectionState by lab.connection.state.collectAsState()
    val servicesProblem: String? by lab.servicesProblem.collectAsState()
    val message: String by lab.message.collectAsState()
    val size: CopySize by lab.size.collectAsState()
    val files: List<DriveFile>? by lab.files.collectAsState()
    val tries: List<Try> by lab.journal.tries.collectAsState()
    val events: List<Event> by lab.diary.events.collectAsState()
    val usable: Boolean = servicesProblem == null
    val connected: Boolean = usable && state == ConnectionState.CONNECTED

    MaterialTheme {
        Surface {
            LazyColumn(
                modifier = Modifier.safeDrawingPadding().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text(text = "Prueba de Drive", style = MaterialTheme.typography.headlineMedium) }
                item { Text(text = statusText(state, servicesProblem), style = MaterialTheme.typography.titleMedium) }
                if (message.isNotEmpty()) item { Text(message) }
                if (!connected) {
                    item { Button(onClick = onConnect, enabled = usable, modifier = Modifier.fillMaxWidth()) { Text(connectText(state)) } }
                }
                item { SizeChoice(chosen = size, onChoose = { lab.size.value = it }) }
                item { ActionButton(text = "Ver qué hay en Drive", enabled = connected, onClick = lab::list) }
                item { ActionButton(text = "Borrar todo lo de Drive", enabled = connected, onClick = lab::deleteAll) }
                item { Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Compartir el resumen") } }
                files?.let { found ->
                    item { Text(text = "En Drive: ${found.size}", style = MaterialTheme.typography.titleMedium) }
                    items(items = found, key = DriveFile::id) { file -> FileRow(lab, file) }
                }
                item { Text(text = "Con la app cerrada:\n" + lab.backgroundCopies(events)) }
                item { Text(text = "Intentos: ${tries.size}", style = MaterialTheme.typography.titleMedium) }
                items(items = tries, key = Try::id) { attempt ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(text = tryText(attempt, lab.processId, ZoneId.systemDefault()), modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeChoice(chosen: CopySize, onChoose: (CopySize) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CopySize.entries.forEach { size ->
            FilterChip(selected = size == chosen, onClick = { onChoose(size) }, label = { Text("Copia de ${size.label}") })
        }
    }
}

@Composable
private fun ActionButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(text) }
}

@Composable
private fun FileRow(lab: Lab, file: DriveFile) {
    val name: CopyName? = CopyName.parse(file.name)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = name?.let { "${momentText(it.writtenAt, ZoneId.systemDefault())} · ${file.size / 1000} KB\n${lab.originOf(it)}" } ?: file.name,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { lab.readBack(file) }) { Text("Leer") }
    }
}

private fun statusText(state: ConnectionState, servicesProblem: String?): String = when {
    servicesProblem != null -> "Este teléfono no tiene los servicios de Google que hacen falta: $servicesProblem. Aquí no se puede usar Drive."
    state == ConnectionState.NEVER -> "No estás conectado. Al salir de la app no se sube nada."
    state == ConnectionState.LOST -> "Google ya no da acceso a tu Drive. Al salir no se sube nada. Puedes volver a conectar."
    else -> "Conectado. Cada vez que sales de la app se sube una copia."
}

private fun connectText(state: ConnectionState): String =
    if (state == ConnectionState.LOST) "Volver a conectar" else "Conectar mi cuenta de Google"
