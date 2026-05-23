package com.example.ui

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.LiveComment
import com.example.data.LiveStream
import com.example.data.UserAccount
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class FloatingHeart(
    val id: String = UUID.randomUUID().toString(),
    val startX: Float, // Starting horizontal displacement
    val scale: Float, // Heart scale multiplier
    val color: Color,
    val createdAt: Long = System.currentTimeMillis()
)

class LiveViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database)
        
        // Initialize admin and default data in background
        viewModelScope.launch {
            repository.initDatabaseIfNeeded()
        }
    }

    // Auth state
    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

    // Active live streams
    val activeStreams: StateFlow<List<LiveStream>> = repository.activeLiveStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All registered users (for Admin dashboard)
    val allUsers: StateFlow<List<UserAccount>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current joined stream
    private val _currentStream = MutableStateFlow<LiveStream?>(null)
    val currentStream: StateFlow<LiveStream?> = _currentStream.asStateFlow()

    // Floating heart state
    private val _hearts = MutableStateFlow<List<FloatingHeart>>(emptyList())
    val hearts: StateFlow<List<FloatingHeart>> = _hearts.asStateFlow()

    // Observe comments for the currently active live stream
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentComments: StateFlow<List<LiveComment>> = _currentStream
        .flatMapLatest { live ->
            if (live != null) {
                repository.getCommentsForLive(live.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Job that simulates comment flow and visitor entry during simulation
    private var simulationJob: Job? = null

    // Pre-configured simulation variables
    private val mockComments = listOf(
        "¡Hola! Genial transmisión 😮🔥",
        "Me encanta este vivo, crack!",
        "¡Saludos desde México! 👋🇲🇽",
        "¡Qué pro eres!",
        "Excelente iniciativa",
        "Espectacular, te mereces el verificado 😎",
        "¡MANUEL_MODS_GAMES es el mejor moderador!",
        "jajaja está genial esto 😂",
        "Sigue así bro! 💪",
        "¿Cuándo es el próximo live?",
        "¡Te acabo de regalar un me gusta!",
        "¡Me encantan las animaciones!",
        "¿Esto se puede compartir?",
        "OMG!! 😭❤️",
        "¡Agrégame por favor!",
        "¿Quién más está viendo esto en vivo?"
    )

    private val mockUsers = listOf(
        "juan_gonzales", "sofia_estelar", "carlos_tv", "alexa_gaming",
        "nico_99", "andrea_ritmo", "pedro_vlogs", "laura_azul",
        "matias_flow", "vale_stars", "dilan_gamer", "brian_mods"
    )

    private val heartColors = listOf(
        Color(0xFFFF2D55), // Pink/Red
        Color(0xFFFF9500), // Orange
        Color(0xFF5AC8FA), // Light Blue
        Color(0xFF4CD964), // Green
        Color(0xFF5856D6), // Purple
        Color(0xFFFF2D55), // Hot pink
        Color(0xFFFFCC00)  // Yellow
    )

    // Log-in
    suspend fun login(usernameInput: String, passwordInput: String): String? {
        val trimmed = usernameInput.trim()
        if (trimmed.isEmpty()) return "El nombre de usuario no puede estar vacío"

        val user = repository.getUserByUsername(trimmed)
        if (user == null) {
            return "El usuario no existe. Regístrate para crear una cuenta."
        }
        
        // Check ban state
        if (user.isCurrentlyBanned()) {
            val banMsg = if (user.banUntil == null || user.banUntil <= 0) {
                "Estás baneado permanentemente. Razón: ${user.banReason ?: "Incumplimiento de normas"}"
            } else {
                val remMinutes = (user.banUntil - System.currentTimeMillis()) / 60000
                "Estás suspendido por $remMinutes minutos más. Razón: ${user.banReason ?: "Advertencia"}"
            }
            return banMsg
        }

        if (user.password != passwordInput) {
            return "Contraseña incorrecta."
        }

        _currentUser.value = user
        return null
    }

    // Register
    suspend fun register(usernameInput: String, passwordInput: String): String? {
        val trimmed = usernameInput.trim()
        if (trimmed.isEmpty()) return "El usuario no puede estar vacío"
        if (trimmed.contains(" ")) return "El usuario no debe contener espacios"
        if (passwordInput.length < 3) return "La contraseña debe tener al menos 3 caracteres"

        val exists = repository.getUserByUsername(trimmed)
        if (exists != null) {
            return "El nombre de usuario ya está registrado."
        }

        // Special check: If user registers as MANUEL_MODS_GAMES directly,
        // make them primary administrator automatically
        val isAdmin = trimmed.equals("MANUEL_MODS_GAMES", ignoreCase = true)
        val newUser = UserAccount(
            username = trimmed,
            password = passwordInput,
            isVerified = isAdmin,
            isModerator = isAdmin,
            isBanned = false
        )

        repository.createOrUpdateUser(newUser)
        _currentUser.value = newUser
        return null
    }

    // Log out
    fun logout() {
        _currentUser.value = null
    }

    // Go live
    fun startNewLive(title: String, style: Int) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val liveId = repository.startLiveStream(user.username, title, style)
            val createdLive = repository.getLiveStreamById(liveId)
            if (createdLive != null) {
                joinLiveRoom(createdLive)
            }
        }
    }

    // Join live
    fun joinLiveRoom(live: LiveStream) {
        _currentStream.value = live
        startSimulation(live.id)
        
        // Add live join system comment
        val user = _currentUser.value
        if (user != null) {
            viewModelScope.launch {
                repository.addComment(
                    liveStreamId = live.id,
                    username = "Sistema",
                    text = "¡@${user.username} se ha unido dándole color al directo!",
                    isSystemMsg = true
                )
            }
        }
    }

    // Exit live
    fun exitLiveRoom() {
        stopSimulation()
        _currentStream.value = null
        _hearts.value = emptyList()
    }

    // Post comment
    fun postComment(text: String) {
        val user = _currentUser.value ?: return
        val current = _currentStream.value ?: return
        if (text.trim().isEmpty()) return

        viewModelScope.launch {
            repository.addComment(
                liveStreamId = current.id,
                username = user.username,
                text = text.trim()
            )
        }
    }

    // Heart Likes and floating elements
    fun addLike() {
        val current = _currentStream.value ?: return
        viewModelScope.launch {
            val updated = current.copy(likeCount = current.likeCount + 1)
            repository.updateLiveStream(updated)
            _currentStream.value = updated

            // Add floating heart element
            val randomHeart = FloatingHeart(
                startX = (-80..80).random().toFloat(),
                scale = (0.7f + (0..6).random() * 0.1f),
                color = heartColors.random()
            )
            _hearts.update { it + randomHeart }

            // Prune hearts after 2 seconds to avoid memory issues
            viewModelScope.launch {
                delay(2000)
                _hearts.update { list -> list.filter { it.id != randomHeart.id } }
            }
        }
    }

    // Share action (simulation metrics)
    fun simulateShare() {
        val current = _currentStream.value ?: return
        viewModelScope.launch {
            // Sharing sends a system message
            val sharer = _currentUser.value?.username ?: "Invitado"
            repository.addComment(
                liveStreamId = current.id,
                username = "Sistema",
                text = "¡@$sharer compartió esta transmisión en vivo!",
                isSystemMsg = true
            )
        }
    }

    // ADMIN/MODERATION POWERS
    
    // Toggle verified status of any account
    fun toggleVerification(username: String) {
        viewModelScope.launch {
            val targetUser = repository.getUserByUsername(username) ?: return@launch
            val updated = targetUser.copy(isVerified = !targetUser.isVerified)
            repository.createOrUpdateUser(updated)
            
            // If current user is updated, sync local current user
            if (_currentUser.value?.username == username) {
                _currentUser.value = updated
            }
        }
    }

    // Toggle Moderator privilege
    fun toggleModerator(username: String) {
        viewModelScope.launch {
            val targetUser = repository.getUserByUsername(username) ?: return@launch
            val updated = targetUser.copy(isModerator = !targetUser.isModerator)
            repository.createOrUpdateUser(updated)
            
            if (_currentUser.value?.username == username) {
                _currentUser.value = updated
            }
        }
    }

    // Delete user account permanently
    fun deleteUserAccount(username: String) {
        viewModelScope.launch {
            repository.deleteUserByUsername(username)
            if (_currentUser.value?.username == username) {
                _currentUser.value = null
            }
        }
    }

    // Force close live stream (Deactivate)
    fun terminateLive(liveStreamId: Long) {
        viewModelScope.launch {
            repository.terminateLiveStream(liveStreamId)
            if (_currentStream.value?.id == liveStreamId) {
                _currentStream.value = null
                _hearts.value = emptyList()
                stopSimulation()
            }
        }
    }

    // Delete live transmission permanently
    fun deleteLivePermanently(liveStreamId: Long) {
        viewModelScope.launch {
            repository.deleteLiveStreamPermanently(liveStreamId)
            if (_currentStream.value?.id == liveStreamId) {
                _currentStream.value = null
                _hearts.value = emptyList()
                stopSimulation()
            }
        }
    }

    // Ban user
    // durationMinutes: 0 for permanent, or specific minutes
    fun banUserAccount(username: String, durationMinutes: Int, reason: String) {
        viewModelScope.launch {
            val targetUser = repository.getUserByUsername(username) ?: return@launch
            
            val banTime = if (durationMinutes > 0) {
                System.currentTimeMillis() + (durationMinutes * 60 * 1000L)
            } else {
                0L // Permanent symbol
            }

            val updated = targetUser.copy(
                isBanned = true,
                banReason = reason,
                banUntil = banTime
            )
            repository.createOrUpdateUser(updated)

            // Force termination of target's live stream if they are broadcasting
            val activeLives = repository.activeLiveStreams.stateIn(viewModelScope).value
            activeLives.forEach { live ->
                if (live.hostUsername == username) {
                    repository.terminateLiveStream(live.id)
                }
            }

            // If target is logged out, or if current user being banned matches target:
            if (_currentUser.value?.username == username) {
                logout()
            }
        }
    }

    // Unban user account
    fun unbanUserAccount(username: String) {
        viewModelScope.launch {
            val targetUser = repository.getUserByUsername(username) ?: return@launch
            val updated = targetUser.copy(
                isBanned = false,
                banReason = null,
                banUntil = null
            )
            repository.createOrUpdateUser(updated)
        }
    }

    // Simulated Chat Ticker
    private fun startSimulation(liveStreamId: Long) {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            while (true) {
                delay((1500..4000).random().toLong()) // Random ticks between messages

                val current = _currentStream.value ?: break
                if (current.id != liveStreamId) break

                // 75% chance to post mock comment, 25% chance to post mock heart like animation
                if ((0..100).random() < 75) {
                    val mockAuthor = mockUsers.random()
                    // Fetch user info to see if mock author is verified
                    // (Just printing with verification tag if matched)
                    val commentText = mockComments.random()
                    val isSys = (0..10).random() < 2 // 20% system message e.g. joined
                    
                    val text = if (isSys) {
                        "se unió al directo de @${current.hostUsername}."
                    } else {
                        commentText
                    }

                    repository.addComment(
                        liveStreamId = liveStreamId,
                        username = mockAuthor,
                        text = text,
                        isSystemMsg = isSys
                    )

                    // Also tweak active viewers slightly up and down
                    val deltaViewers = (-8..12).random()
                    val newViewers = (current.viewerCount + deltaViewers).coerceAtLeast(3)
                    val updatedLive = current.copy(viewerCount = newViewers)
                    repository.updateLiveStream(updatedLive)
                    _currentStream.value = updatedLive
                } else {
                    // Simulate random heart likes by mock viewers
                    val updatedLive = current.copy(likeCount = current.likeCount + (1..5).random())
                    repository.updateLiveStream(updatedLive)
                    _currentStream.value = updatedLive

                    // Generate a random visual floating heart!
                    val randomHeart = FloatingHeart(
                        startX = (-80..80).random().toFloat(),
                        scale = (0.7f + (0..6).random() * 0.1f),
                        color = heartColors.random()
                    )
                    _hearts.update { it + randomHeart }

                    viewModelScope.launch {
                        delay(2000)
                        _hearts.update { list -> list.filter { it.id != randomHeart.id } }
                    }
                }
            }
        }
    }

    private fun stopSimulation() {
        simulationJob?.cancel()
        simulationJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopSimulation()
    }
}
