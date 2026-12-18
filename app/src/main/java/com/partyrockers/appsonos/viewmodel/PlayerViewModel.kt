package com.partyrockers.appsonos.viewmodel

import android.app.Application
import android.content.Context
import android.app.Activity
import android.content.IntentSender
import android.os.Build
import android.provider.MediaStore
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.partyrockers.appsonos.data.MediaStoreScanner
import com.partyrockers.appsonos.data.MusicFolder
import com.partyrockers.appsonos.data.Playlist
import com.partyrockers.appsonos.data.SonosSpeaker
import com.partyrockers.appsonos.data.Track
import com.partyrockers.appsonos.player.LocalPlayer
import com.partyrockers.appsonos.playback.PlaybackSessionBridge
import com.partyrockers.appsonos.playback.PlaybackSessionService
import com.partyrockers.appsonos.sonos.LocalHttpServer
import com.partyrockers.appsonos.sonos.SonosController
import com.partyrockers.appsonos.sonos.SoapClient
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SortOrder { TITLE, ARTIST, DURATION }

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("app_sonos_prefs", Context.MODE_PRIVATE)
    private val localPlayer = LocalPlayer(application)
    private val sonos = SonosController(application)
    private val httpServer = PlaybackSessionService.streamServer

    init {
        PlaybackSessionBridge.onPlayPause = { togglePlayPause() }
        PlaybackSessionBridge.onNext = { nextTrack() }
        PlaybackSessionBridge.onPrevious = { previousTrack() }
        PlaybackSessionBridge.onVolume = { updateVolume(it) }
    }

    private fun publishPlaybackSession() {
        PlaybackSessionBridge.publish(
            currentTrack,
            isPlaying,
            sonosConnected && isPlaying,
            effectiveVolume.coerceIn(0, 100),
        )
    }

    // --- Biblioteca y cola ---
    // Vacías al inicio: nada inventado. Se llenan solo con archivos reales.
    var allTracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var playlists by mutableStateOf(loadPlaylists())
        private set
    var folders by mutableStateOf<List<MusicFolder>>(emptyList())
        private set

    // --- Rola actual ---
    // Null cuando no hay nada cargado: la UI muestra "No hay música cargada".
    var currentTrack by mutableStateOf<Track?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var queue by mutableStateOf<List<Track>>(emptyList())
        private set
    var queueRestoreIds by mutableStateOf(
        prefs.getString("queue_ids", null)?.let { raw ->
            runCatching { JSONArray(raw).let { a -> List(a.length()) { i -> a.getString(i) } } }.getOrDefault(emptyList())
        } ?: emptyList(),
    )
        private set
    var libraryMessage by mutableStateOf("") 
        private set

    // --- Volumen ---
    var volume by mutableIntStateOf(55) // 0..100
        private set
    /** Volumen efectivo de salida (0..100). */
    val effectiveVolume: Int
        get() = volume.coerceIn(0, 100)

    // --- Bocinas ---
    // Vacías al inicio: solo aparecen las que encuentre de verdad
    // "Buscar bocinas en la WiFi". Null = aún sin bocina.
    var speakers by mutableStateOf<List<SonosSpeaker>>(emptyList())
        private set
    var currentSpeaker by mutableStateOf<SonosSpeaker?>(null)
        private set
    var sonosConnected by mutableStateOf(false)
        private set
    var sonosStatus by mutableStateOf("Aún sin bocina. Toca \"Buscar bocinas en la WiFi\".")
        private set

    // --- Escaneo de música real del teléfono ---
    private var hiddenTrackIds by mutableStateOf(prefs.getStringSet("hidden_track_ids", emptySet())?.toSet() ?: emptySet())

    private fun loadPlaylists(): List<Playlist> = runCatching {
        val raw = prefs.getString("playlists_json", "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val item = array.getJSONObject(i)
            val ids = item.getJSONArray("trackIds")
            Playlist(item.getString("id"), item.getString("name"), item.optString("source", "Sonos Next"),
                List(ids.length()) { j -> ids.getString(j) })
        }
    }.getOrDefault(emptyList())

    private fun persistPlaylists() {
        val array = JSONArray()
        playlists.forEach { playlist ->
            val ids = JSONArray()
            playlist.trackIds.forEach(ids::put)
            array.put(JSONObject().put("id", playlist.id).put("name", playlist.name)
                .put("source", playlist.source).put("trackIds", ids))
        }
        prefs.edit().putString("playlists_json", array.toString()).apply()
    }

    private fun persistQueue() {
        val ids = JSONArray()
        queue.forEach { ids.put(it.id) }
        prefs.edit().putString("queue_ids", ids.toString())
            .putString("current_track_id", currentTrack?.id).apply()
    }

    private fun restoreQueue() {
        if (queueRestoreIds.isNotEmpty()) {
            queue = queueRestoreIds.mapNotNull { id -> allTracks.find { it.id == id } }
            val currentId = prefs.getString("current_track_id", null)
            currentTrack = queue.firstOrNull { it.id == currentId } ?: queue.firstOrNull()
            queueRestoreIds = emptyList()
        }
        playlists = playlists.map { p -> p.copy(trackIds = p.trackIds.filter { id -> scannedTracks.any { it.id == id } }) }
    }

    // --- Sonido en el teléfono ---
    // Si la rola también suena en el altavoz del teléfono.
    // Regla por defecto: apagado cuando hay Sonos conectado (el teléfono es
    // solo control y servidor), encendido cuando no hay bocina. El usuario
    // puede cambiarlo con el interruptor; una vez que lo toca, su elección
    // manda y ya no se cambia solo al conectar o desconectar la bocina.
    private var phoneSoundManual: Boolean = prefs.getBoolean("phone_sound_manual", false)

    var phoneSoundOn by mutableStateOf(
        if (phoneSoundManual) {
            prefs.getBoolean("phone_sound_on", true)
        } else {
            true // Al arrancar no hay bocina conectada: suena en el teléfono.
        },
    )
        private set

    // --- Balance izquierda/derecha ---
    // -100 (todo izquierda) .. 0 (centro) .. +100 (todo derecha). Guardado.
    var balance by mutableIntStateOf(prefs.getInt("balance", 0))
        private set
    var balanceStatus by mutableStateOf("Balance listo para salida local.")
        private set

    /** Rolas escaneadas (todas, antes de aplicar carpetas excluidas). */
    private var scannedTracks by mutableStateOf<List<Track>>(emptyList())

    /** Rutas de carpetas que el usuario excluyó. Se guardan en SharedPreferences. */
    var excludedFolders by mutableStateOf(
        prefs.getStringSet("excluded_folders", emptySet())?.toSet() ?: emptySet(),
    )
        private set

    var scanState by mutableStateOf("Aún sin escanear. Toca \"Escanear almacenamiento\".")
        private set
    var isScanning by mutableStateOf(false)
        private set

    // --- Prueba manual de conexión con la bocina ---
    var connectionTestResult by mutableStateOf("")
        private set
    var isTestingConnection by mutableStateOf(false)
        private set

    // --- Biblioteca: búsqueda y orden ---
    var searchQuery by mutableStateOf("")
        private set
    var sortOrder by mutableStateOf(SortOrder.TITLE)
        private set

    val visibleTracks: List<Track>
        get() {
            val filtered = if (searchQuery.isBlank()) {
                allTracks
            } else {
                allTracks.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.artist.contains(searchQuery, ignoreCase = true) ||
                        it.album.contains(searchQuery, ignoreCase = true)
                }
            }
            return when (sortOrder) {
                SortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
                SortOrder.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
                SortOrder.DURATION -> filtered.sortedBy { it.durationSeconds }
            }
        }

    /** Rolas agregadas hace 7 días o menos. */
    val recentTracks: List<Track>
        get() = allTracks.filter { it.addedDaysAgo <= 7 }.sortedBy { it.addedDaysAgo }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun updateSortOrder(order: SortOrder) {
        sortOrder = order
    }

    // --- Reproducción ---

    /** Reproducción desde biblioteca: sustituye la cola por el orden visible. */
    fun playTrack(track: Track) {
        queue = visibleTracks
        startTrack(track)
    }

    /** Reproducción dentro de la cola: conserva exactamente su orden. */
    fun playQueuedTrack(track: Track) {
        startTrack(track)
    }

    private fun startTrack(track: Track) {
        PlaybackSessionBridge.start(getApplication())
        currentTrack = track
        isPlaying = true
        publishPlaybackSession()
        persistQueue()
        // Solo suena en el teléfono si el interruptor está encendido.
        // Con Sonos conectado va apagado por defecto: si no, la rola suena
        // dos veces, en el teléfono al instante y en la bocina ~5 s después
        // (lo que tarda la bocina en buferizar el stream), y se oye horrible.
        if (phoneSoundOn && track.localPath != null) {
            applyLocalAudioSettings()
            localPlayer.playLocalFile(track.localPath)
        } else {
            localPlayer.stop()
        }
        // Se manda a Sonos por HTTP si hay bocina conectada.
        viewModelScope.launch {
            val path = track.localPath
            if (sonosConnected && path != null) {
                httpServer.start()
                val url = httpServer.urlFor(File(path))
                if (url != null) sonos.playTrack(track, url)
            }
        }
    }

    fun togglePlayPause() {
        val track = currentTrack ?: return
        if (isPlaying) {
            isPlaying = false
            publishPlaybackSession()
            if (phoneSoundOn) localPlayer.pause()
            viewModelScope.launch { sonos.pause() }
        } else {
            isPlaying = true
            publishPlaybackSession()
            if (phoneSoundOn && track.localPath != null) {
                applyLocalAudioSettings()
                if (localPlayer.hasMedia) localPlayer.resume() else localPlayer.playLocalFile(track.localPath)
            }
            viewModelScope.launch { sonos.play() }
        }
    }

    fun playPlaylist(playlist: Playlist, selectedTrack: Track) {
        val playlistTracks = tracksOf(playlist)
        if (playlistTracks.isEmpty()) return
        queue = playlistTracks
        startTrack(selectedTrack)
    }

    fun nextTrack() {
        if (queue.isEmpty()) return
        val current = currentTrack
        if (current == null) {
            queue.firstOrNull()?.let { playTrack(it) }
            return
        }
        val index = queue.indexOf(current)
        val next = queue.getOrNull(index + 1) ?: queue.firstOrNull() ?: return
        // No llamar playTrack(): reiniciaría la cola con toda la biblioteca.
        startTrack(next)
    }

    fun previousTrack() {
        if (queue.isEmpty()) return
        val current = currentTrack
        if (current == null) {
            queue.firstOrNull()?.let { playTrack(it) }
            return
        }
        val index = queue.indexOf(current)
        val prev = if (index > 0) queue[index - 1] else queue.lastOrNull() ?: return
        startTrack(prev)
    }

    fun updateVolume(value: Int) {
        volume = value.coerceIn(0, 100)
        publishPlaybackSession()
        if (phoneSoundOn) localPlayer.setVolume(volume / 100f)
        // El volumen que se manda a Sonos es el efectivo, sin pasar de 100.
        val toSonos = effectiveVolume.coerceIn(0, 100)
        viewModelScope.launch {
            sonos.setVolume(toSonos)
            // El balance se expresa como volumen independiente de los canales LF/RF.
            if (balance != 0) {
                val applied = sonos.setBalance(balance, toSonos)
                balanceStatus = if (applied) "Balance aplicado en Sonos (LF/RF)." else "Sonos no confirmó el balance por canales; solo se aplica en el teléfono."
            }
        }
    }

    // --- Sonido en el teléfono y balance ---

    /** Volumen y balance actuales aplicados al reproductor local. */
    private fun applyLocalAudioSettings() {
        localPlayer.setVolume(volume / 100f)
        localPlayer.setBalance(balance)
    }

    /** Manda el balance guardado a la bocina, si hay una conectada. */
    private fun applyBalanceToSonos() {
        if (!sonosConnected) {
            balanceStatus = "Balance aplicado solo al audio del teléfono."
            return
        }
        val toSonos = effectiveVolume.coerceIn(0, 100)
        viewModelScope.launch {
            val applied = sonos.setBalance(balance, toSonos)
            balanceStatus = when {
                balance == 0 && applied -> "Balance centrado en Sonos."
                applied -> "Balance aplicado en Sonos (LF/RF)."
                else -> "Sonos no confirmó el balance por canales; solo se aplica en el teléfono."
            }
        }
    }

    /** Interruptor "Sonido en el teléfono". La elección del usuario se guarda y manda. */
    fun setPhoneSoundEnabled(on: Boolean) {
        phoneSoundManual = true
        phoneSoundOn = on
        prefs.edit()
            .putBoolean("phone_sound_manual", true)
            .putBoolean("phone_sound_on", on)
            .apply()
        if (!on) {
            localPlayer.stop()
        } else {
            val track = currentTrack
            if (isPlaying && track?.localPath != null) {
                // Empieza desde el inicio en el teléfono: la bocina sigue
                // donde iba, no hay forma de saber en qué segundo va sin
                // preguntarle su posición (no implementado).
                applyLocalAudioSettings()
                if (localPlayer.hasMedia) localPlayer.resume() else localPlayer.playLocalFile(track.localPath)
            }
        }
    }

    /** Mientras se arrastra el slider: solo cambia el sonido local, sin mandar SOAP. */
    fun previewBalance(value: Int) {
        balance = value.coerceIn(-100, 100)
        localPlayer.setBalance(balance)
    }

    /** Al soltar el slider: guarda el balance y lo manda a la bocina. */
    fun updateBalance(value: Int) {
        balance = value.coerceIn(-100, 100)
        prefs.edit().putInt("balance", balance).apply()
        localPlayer.setBalance(balance)
        applyBalanceToSonos()
    }

    // --- Bocinas Sonos ---

    fun selectSpeaker(speaker: SonosSpeaker) {
        currentSpeaker = speaker
        sonos.selectSpeaker(speaker)
        sonosConnected = true
        publishPlaybackSession()
        sonosStatus = "Conectada a ${speaker.name} (${speaker.ip})"
        // Con bocina, el teléfono deja de sonar por defecto (si el usuario
        // no tocó el interruptor): si no, la rola suena dos veces.
        if (!phoneSoundManual) phoneSoundOn = false
        if (!phoneSoundOn) localPlayer.stop()
        applyBalanceToSonos()
    }

    fun discoverSpeakers() {
        sonosStatus = "Buscando bocinas en la WiFi…"
        viewModelScope.launch {
            try {
                val found = sonos.discoverSpeakers()
                if (found.isNotEmpty()) {
                    speakers = found
                    currentSpeaker = found[0]
                    sonos.selectSpeaker(found[0])
                    sonosConnected = true
                    publishPlaybackSession()
                    sonosStatus = "Conexión verificada: ${found.size} bocina(s) Sonos"
                    if (!phoneSoundManual) phoneSoundOn = false
                    if (!phoneSoundOn) localPlayer.stop()
                    applyBalanceToSonos()
                } else {
                    speakers = emptyList()
                    currentSpeaker = null
                    sonos.selectSpeaker(null)
                    sonosConnected = false
                    publishPlaybackSession()
                    sonosStatus = "No se encontró una bocina Sonos accesible por SSDP y SOAP"
                    if (!phoneSoundManual) phoneSoundOn = true
                }
            } catch (error: Exception) {
                speakers = emptyList()
                currentSpeaker = null
                sonos.selectSpeaker(null)
                sonosConnected = false
                publishPlaybackSession()
                sonosStatus = "Falló la búsqueda: ${error.message ?: "error de red"}"
                if (!phoneSoundManual) phoneSoundOn = true
            }
        }
    }

    /**
     * Recupera la sesión de control: redescubre la bocina y verifica que
     * responda. No es un reinicio eléctrico ni un reset de fábrica.
     */
    fun resetSpeakerConnection() {
        val previous = currentSpeaker
        if (isTestingConnection) return
        isTestingConnection = true
        connectionTestResult = "Restableciendo conexión con Sonos…"
        sonosStatus = "Reiniciando la sesión de control…"
        viewModelScope.launch {
            val found = runCatching { sonos.discoverSpeakers(timeoutMs = 5_000) }.getOrDefault(emptyList())
            val restored = found.firstOrNull { it.uuid.equals(previous?.uuid, ignoreCase = true) }
                ?: found.firstOrNull { it.ip == previous?.ip }
            speakers = found
            if (restored != null) {
                currentSpeaker = restored
                sonos.selectSpeaker(restored)
                sonosConnected = true
                publishPlaybackSession()
                sonosStatus = "Conexión restablecida con ${restored.name}."
                connectionTestResult = "Sonos responde correctamente en ${restored.ip}."
                applyBalanceToSonos()
                if (!phoneSoundManual) phoneSoundOn = false
                if (!phoneSoundOn) localPlayer.stop()
            } else {
                currentSpeaker = null
                sonos.selectSpeaker(null)
                sonosConnected = false
                publishPlaybackSession()
                sonosStatus = "No se pudo recuperar la bocina. Comprueba alimentación y Wi-Fi."
                connectionTestResult = "No hay respuesta de la bocina. Este botón no puede liberar una protección eléctrica ni hacer un reset de fábrica."
                if (!phoneSoundManual) phoneSoundOn = true
            }
            isTestingConnection = false
        }
    }

    // --- Escaneo de música y carpetas ---

    fun isFolderExcluded(path: String): Boolean = path in excludedFolders

    fun setFolderExcluded(path: String, excluded: Boolean) {
        excludedFolders = if (excluded) {
            excludedFolders + path
        } else {
            excludedFolders - path
        }
        prefs.edit().putStringSet("excluded_folders", excludedFolders).apply()
        applyFolderFilter()
    }

    /** Biblioteca y carpetas según las carpetas que el usuario dejó incluidas. */
    private fun applyFolderFilter() {
        allTracks = scannedTracks.filter { it.folder !in excludedFolders && it.id !in hiddenTrackIds }
        folders = scannedTracks.filter { it.id !in hiddenTrackIds }
            .groupBy { it.folder }
            .map { (path, tracks) ->
                MusicFolder(
                    path = path,
                    name = path.substringAfterLast("/").ifBlank { path },
                    trackCount = tracks.size,
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    /** Lee la música real del teléfono. Se llama solo tras dar el permiso. */
    fun scanLibrary() {
        if (isScanning) return
        isScanning = true
        scanState = "Escaneando…"
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                MediaStoreScanner.scan(getApplication())
            }
            scannedTracks = found
            applyFolderFilter()
            queue = queue.filter { queued -> found.any { it.id == queued.id } }
            if (currentTrack != null && found.none { it.id == currentTrack?.id }) currentTrack = null
            restoreQueue()
            playlists = playlists.map { p -> p.copy(trackIds = p.trackIds.filter { id -> found.any { it.id == id } }) }
            persistPlaylists()
            persistQueue()
            scanState = if (found.isEmpty()) {
                "No se encontró música en el almacenamiento"
            } else {
                "Se encontraron ${found.size} rolas en ${folders.size} carpetas"
            }
            isScanning = false
        }
    }

    fun onScanPermissionDenied() {
        scanState = "Sin permiso no puedo leer tu música. Toca Escanear de nuevo para permitirlo."
    }

    // --- Prueba manual de conexión teléfono-bocina ---

    fun testConnection() {
        val speaker = currentSpeaker
        if (speaker == null) {
            connectionTestResult = "Primero busca bocinas en la WiFi"
            return
        }
        if (isTestingConnection) return
        isTestingConnection = true
        connectionTestResult = "Probando conexión…"
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    SoapClient.getText("http://${speaker.ip}:1400/xml/device_description.xml")
                    SoapClient.getZoneGroupState(speaker.ip)
                    "Conexión OK: ${speaker.model} responde en ${speaker.ip}"
                } catch (_: Exception) {
                    "Sin respuesta de ${speaker.ip}: revisa que la bocina esté encendida y en la misma WiFi"
                }
            }
            connectionTestResult = result
            isTestingConnection = false
        }
    }

    // --- Playlists ---

    fun createPlaylist(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || playlists.any { it.name.equals(trimmed, ignoreCase = true) }) return false
        val newPlaylist = Playlist(
            id = "p${System.currentTimeMillis()}",
            name = trimmed,
            source = "Sonos Next",
            trackIds = emptyList(),
        )
        playlists = playlists + newPlaylist
        persistPlaylists()
        return true
    }

    fun renamePlaylist(playlistId: String, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || playlists.any { it.id != playlistId && it.name.equals(trimmed, ignoreCase = true) }) return false
        playlists = playlists.map { if (it.id == playlistId) it.copy(name = trimmed) else it }
        persistPlaylists()
        return true
    }

    fun createPlaylistWithTrack(name: String, trackId: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || playlists.any { it.name.equals(trimmed, ignoreCase = true) }) return false
        playlists = playlists + Playlist("p${System.currentTimeMillis()}", trimmed, "Sonos Next", listOf(trackId))
        persistPlaylists()
        return true
    }

    fun deletePlaylist(playlistId: String) {
        playlists = playlists.filterNot { it.id == playlistId }
        persistPlaylists()
    }

    fun addFolderToPlaylist(folderPath: String, playlistId: String) {
        val folderTracks = allTracks.filter { it.folder == folderPath }.map { it.id }
        playlists = playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(trackIds = (playlist.trackIds + folderTracks).distinct())
            } else playlist
        }
        persistPlaylists()
    }

    fun addTrackToPlaylist(trackId: String, playlistId: String) {
        playlists = playlists.map { playlist ->
            if (playlist.id == playlistId && trackId !in playlist.trackIds) playlist.copy(trackIds = playlist.trackIds + trackId)
            else playlist
        }
        persistPlaylists()
    }

    fun moveTrackInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        playlists = playlists.map { playlist ->
            if (playlist.id != playlistId) return@map playlist
            val ids = playlist.trackIds.toMutableList()
            if (fromIndex !in ids.indices || toIndex !in ids.indices) return@map playlist
            val moved = ids.removeAt(fromIndex)
            ids.add(toIndex, moved)
            playlist.copy(trackIds = ids)
        }
        persistPlaylists()
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        playlists = playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
            } else playlist
        }
        persistPlaylists()
    }

    fun tracksOf(playlist: Playlist): List<Track> =
        playlist.trackIds.mapNotNull { id -> allTracks.find { it.id == id } }

    fun hideTrack(track: Track) {
        hiddenTrackIds = hiddenTrackIds + track.id
        prefs.edit().putStringSet("hidden_track_ids", hiddenTrackIds).apply()
        applyFolderFilter()
        libraryMessage = "Oculta de la biblioteca. El archivo sigue en el teléfono."
    }

    fun deleteTrack(track: Track, activity: Activity) {
        val uri = track.contentUri?.let(Uri::parse)
        if (uri == null) {
            libraryMessage = "No se pudo identificar el archivo para eliminarlo."
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val request = MediaStore.createDeleteRequest(getApplication<Application>().contentResolver, listOf(uri))
                activity.startIntentSenderForResult(request.intentSender, 4202, null, 0, 0, 0)
                libraryMessage = "Confirma la eliminación en Android."
            } else {
                val deleted = getApplication<Application>().contentResolver.delete(uri, null, null) > 0
                libraryMessage = if (deleted) "Archivo eliminado." else "Android no permitió eliminar el archivo."
                if (deleted) scanLibrary()
            }
        } catch (_: Exception) {
            libraryMessage = "Android requiere autorización para eliminar este archivo. No se borró."
        }
    }

    fun clearLibraryMessage() { libraryMessage = "" }

    override fun onCleared() {
        localPlayer.release()
        // El servidor HTTP pertenece al servicio multimedia en primer plano.
        // No detenerlo al destruir la pantalla: Sonos puede seguir leyendo el archivo.
        persistQueue()
        persistPlaylists()
        super.onCleared()
    }
}
