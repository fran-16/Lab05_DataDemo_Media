package com.rezzalab.demodata.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rezzalab.demodata.DemoDataApp
import com.rezzalab.demodata.data.local.entity.AudioEntity
import com.rezzalab.demodata.data.local.entity.GpsGoogleEntity
import com.rezzalab.demodata.data.local.entity.GpsSensorsEntity
import com.rezzalab.demodata.data.local.entity.MediaEntity
import com.rezzalab.demodata.data.local.entity.MediaType
import com.rezzalab.demodata.ui.viewmodel.SessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed class ActivityItem {
    abstract val timestamp: Long
    data class Google(val data: GpsGoogleEntity) : ActivityItem() { override val timestamp = data.timestamp }
    data class Sensor(val data: GpsSensorsEntity) : ActivityItem() { override val timestamp = data.timestamp }
    data class Media(val data: MediaEntity) : ActivityItem() { override val timestamp = data.timestamp }
    data class Audio(val data: AudioEntity) : ActivityItem() { override val timestamp = data.timestamp }
}

@Composable
fun ProfileScreen(sessionVm: SessionViewModel, onLogout: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as DemoDataApp
    val username by sessionVm.username.collectAsStateWithLifecycle()
    val darkPref by sessionVm.isDarkMode.collectAsStateWithLifecycle()
    val google by app.gpsRepository.googlePoints.collectAsStateWithLifecycle(emptyList())
    val sensors by app.gpsRepository.sensorsPoints.collectAsStateWithLifecycle(emptyList())
    val media by app.mediaRepository.allMedia.collectAsStateWithLifecycle(emptyList())
    val audios by app.audioRepository.allAudios.collectAsStateWithLifecycle(emptyList())
    var activity by remember { mutableStateOf<List<ActivityItem>>(emptyList()) }
    var detail by remember { mutableStateOf<ActivityItem?>(null) }

    LaunchedEffect(google, sensors, media, audios) {
        activity = withContext(Dispatchers.Default) {
            buildList {
                addAll(google.map(ActivityItem::Google))
                addAll(sensors.map(ActivityItem::Sensor))
                addAll(media.map(ActivityItem::Media))
                addAll(audios.map(ActivityItem::Audio))
            }.sortedByDescending { it.timestamp }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Perfil: ${username ?: "jkn"}", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth()) {
            Text("Modo oscuro", Modifier.fillMaxWidth(0.8f))
            Switch(darkPref ?: isSystemInDarkTheme(), sessionVm::setDarkMode)
        }
        HorizontalDivider()
        Text("Mi actividad", style = MaterialTheme.typography.titleLarge)
        LazyColumn(Modifier.fillMaxWidth().height(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(activity, key = { "${it::class.simpleName}-${it.timestamp}" }) { item ->
                Card(Modifier.fillMaxWidth().clickable { detail = item }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(label(item))
                        Text(SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp)))
                    }
                }
            }
        }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
    }

    detail?.let { item ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(label(item)) },
            text = { Text(details(item)) },
            confirmButton = {
                Row {
                    if (item is ActivityItem.Media || item is ActivityItem.Audio) {
                        TextButton(onClick = {
                            val path = if (item is ActivityItem.Media) item.data.filePath else (item as ActivityItem.Audio).data.filePath
                            val mime = when {
                                item is ActivityItem.Audio -> "audio/*"
                                (item as ActivityItem.Media).data.type == MediaType.PHOTO.name -> "image/*"
                                else -> "video/*"
                            }
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(path))
                            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                        }) { Text("Abrir") }
                    }
                    TextButton(onClick = { detail = null }) { Text("Cerrar") }
                }
            }
        )
    }
}

private fun label(item: ActivityItem) = when (item) {
    is ActivityItem.Google -> "GNSS Google"
    is ActivityItem.Sensor -> "GNSS Sensor"
    is ActivityItem.Media -> item.data.type
    is ActivityItem.Audio -> "Audio"
}

private fun details(item: ActivityItem) = when (item) {
    is ActivityItem.Google -> "Lat: ${item.data.latitude}\nLon: ${item.data.longitude}\nPrecisión: ±${item.data.accuracy}m"
    is ActivityItem.Sensor -> "Lat: ${item.data.latitude}\nLon: ${item.data.longitude}\nAltitud: ${item.data.altitude}"
    is ActivityItem.Media -> "Ruta: ${item.data.filePath}\nTamaño: ${item.data.sizeBytes / 1024} KB"
    is ActivityItem.Audio -> "Ruta: ${item.data.filePath}\nDuración: ${item.data.durationMs / 1000}s"
}
