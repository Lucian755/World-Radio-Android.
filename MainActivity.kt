package com.worldradio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.launch

private val Bg = Color(0xFF0B0D12)
private val Panel = Color(0xFF171B25)
private val Accent = Color(0xFF7C5CFC)

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    private val repo = RadioRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Bg, surface = Panel, primary = Accent,
                onBackground = Color.White, onSurface = Color.White
            )) {
                WorldRadioScreen(
                    loadStations = { q, c -> repo.search(q, c) },
                    onPlay = { station ->
                        player.setMediaItem(MediaItem.fromUri(station.url))
                        player.prepare()
                        player.play()
                    },
                    onPause = { player.pause() }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // El reproductor sigue activo durante cambios de pantalla; se libera al cerrar la actividad.
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}

@Composable
private fun WorldRadioScreen(
    loadStations: suspend (String, String) -> List<RadioStation>,
    onPlay: (RadioStation) -> Unit,
    onPause: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
    var selected by remember { mutableStateOf<RadioStation?>(null) }
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val favorites = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            loading = true
            error = ""
            try { stations = loadStations(query, country) }
            catch (_: Exception) { error = "No se pudo cargar el catálogo. Comprueba tu conexión." }
            loading = false
        }
    }
    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize().background(Bg).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Public, null, tint = Accent, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("WORLD RADIO", fontSize = 23.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("El mundo suena aquí", color = Color.LightGray, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar emisora, ciudad o nombre…") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Color(0xFF3A4050),
                focusedTextColor = Color.White, unfocusedTextColor = Color.White
            )
        )
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = country, onValueChange = { country = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("País (ej. Spain, Romania)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent, unfocusedBorderColor = Color(0xFF3A4050),
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { refresh() }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("Buscar")
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("EMISORAS DEL MUNDO", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent) }
            error.isNotBlank() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(error, color = Color.LightGray) }
            stations.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("No hay resultados. Prueba otra búsqueda.", color = Color.LightGray) }
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(stations) { station ->
                    val fav = favorites.contains(station.url)
                    Row(
                        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp))
                            .clickable { selected = station; onPlay(station); playing = true }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(42.dp).background(Color(0xFF29243F), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, null, tint = Accent)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(station.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(listOf(station.country, station.language, station.codec).filter { it.isNotBlank() }.joinToString(" • "), color = Color.Gray, fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { if (fav) favorites.remove(station.url) else favorites.add(station.url) }) {
                            Icon(if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (fav) Color(0xFFFF5B83) else Color.Gray)
                        }
                    }
                }
            }
        }
        selected?.let { station ->
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().background(Color(0xFF211B38), RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SONANDO AHORA", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(station.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(station.country, color = Color.LightGray, fontSize = 12.sp)
                }
                IconButton(onClick = { if (playing) onPause() else onPlay(station); playing = !playing }) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text("Catálogo comunitario Radio-Browser • requiere conexión a Internet", color = Color.DarkGray, fontSize = 10.sp)
    }
}
