package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class AppRepository(private val database: AppDatabase) {
    private val userDao = database.userDao()
    private val liveStreamDao = database.liveStreamDao()
    private val liveCommentDao = database.liveCommentDao()

    // Users
    val allUsers: Flow<List<UserAccount>> = userDao.getAllUsers()
    
    suspend fun getUserByUsername(username: String): UserAccount? {
        return userDao.getUserByUsername(username)
    }

    suspend fun createOrUpdateUser(user: UserAccount) {
        userDao.insertUser(user)
    }

    suspend fun deleteUser(user: UserAccount) {
        userDao.deleteUser(user)
    }

    suspend fun deleteUserByUsername(username: String) {
        userDao.deleteUserByUsername(username)
        // Also deactivate their live streams
        val activeLives = liveStreamDao.getActiveLiveStreams().firstOrNull() ?: emptyList()
        activeLives.forEach { live ->
            if (live.hostUsername.equals(username, ignoreCase = true)) {
                liveStreamDao.deactivateLiveStream(live.id)
            }
        }
    }

    // Live Streams
    val activeLiveStreams: Flow<List<LiveStream>> = liveStreamDao.getActiveLiveStreams()

    suspend fun getLiveStreamById(id: Long): LiveStream? {
        return liveStreamDao.getLiveStreamById(id)
    }

    suspend fun startLiveStream(hostUsername: String, title: String, style: Int = 0): Long {
        val stream = LiveStream(
            hostUsername = hostUsername,
            title = title,
            viewerCount = (10..550).random(),
            likeCount = (50..300).random(),
            isActive = true,
            streamStyle = style
        )
        val liveId = liveStreamDao.insertLiveStream(stream)
        
        // Add a system comment that the stream started
        liveCommentDao.insertComment(
            LiveComment(
                liveStreamId = liveId,
                username = "Sistema",
                text = "¡@$hostUsername ha comenzado una transmisión en vivo!",
                isSystemMsg = true
            )
        )
        return liveId
    }

    suspend fun updateLiveStream(live: LiveStream) {
        liveStreamDao.updateLiveStream(live)
    }

    suspend fun terminateLiveStream(id: Long) {
        liveStreamDao.deactivateLiveStream(id)
    }

    suspend fun deleteLiveStreamPermanently(id: Long) {
        liveStreamDao.deleteLiveStream(id)
        liveCommentDao.deleteCommentsForLive(id)
    }

    // Comments
    fun getCommentsForLive(liveStreamId: Long): Flow<List<LiveComment>> {
        return liveCommentDao.getCommentsForLive(liveStreamId)
    }

    suspend fun addComment(liveStreamId: Long, username: String, text: String, isSystemMsg: Boolean = false) {
        liveCommentDao.insertComment(
            LiveComment(
                liveStreamId = liveStreamId,
                username = username,
                text = text,
                isSystemMsg = isSystemMsg
            )
        )
    }

    // Populate helper
    suspend fun initDatabaseIfNeeded() {
        val admin = userDao.getUserByUsername("MANUEL_MODS_GAMES")
        if (admin == null) {
            // First time setup: Create default admin
            val rootAdmin = UserAccount(
                username = "MANUEL_MODS_GAMES",
                password = "123", // Simple Password as default
                isVerified = true,
                isModerator = true,
                isBanned = false
            )
            userDao.insertUser(rootAdmin)

            // Create other typical host users
            userDao.insertUser(UserAccount("gamer_pro", "123", isVerified = true, isModerator = false))
            userDao.insertUser(UserAccount("maria_dance", "123", isVerified = false, isModerator = false))
            userDao.insertUser(UserAccount("el_pepe", "123", isVerified = false, isModerator = false))
            userDao.insertUser(UserAccount("lucia_musica", "123", isVerified = true, isModerator = false))

            // Start default mock live streams
            val live1 = startLiveStream("gamer_pro", "🔴 TORNEO DIARIO DE MINECRAFT CON SEGUIDORES! Entra ya", style = 0)
            val live2 = startLiveStream("maria_dance", "Clase de coreografía K-Pop 💃 ¡Aprende conmigo!", style = 1)
            val live3 = startLiveStream("lucia_musica", "Cantando sus canciones favoritas 🎸 acústico relajado", style = 3)

            // Inject some initial chat comments in these streams to make them look populated
            addComment(live1, "Sistema", "¡Bienvenidos al live de @gamer_pro!", isSystemMsg = true)
            addComment(live1, "el_pepe", "¡Qué buena partida hermano!")
            addComment(live1, "sofia_12", "salúdame por faaa")
            addComment(live1, "gamer_pro", "¡Hola a todos! Bienvenidos!")

            addComment(live2, "Sistema", "¡Bienvenidos al live de @maria_dance!", isSystemMsg = true)
            addComment(live2, "juan_dance", "Me encanta ese paso de baile")
            addComment(live2, "dani99", "¡Hola maria! ¿De dónde eres?")

            addComment(live3, "Sistema", "¡Bienvenidos al live de @lucia_musica!", isSystemMsg = true)
            addComment(live3, "musica_fans", "Qué hermosa voz, canta alguna de Shakira")
        }
    }
}
