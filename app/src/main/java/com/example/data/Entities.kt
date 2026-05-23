package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey val username: String,
    val password: String,
    val isVerified: Boolean = false,
    val isModerator: Boolean = false,
    val isBanned: Boolean = false,
    val banReason: String? = null,
    val banUntil: Long? = null // Milliseconds timestamp, null or 0 means infinite/not banned depending on isBanned
) {
    fun getBanStatusMessage(): String {
        if (!isBanned) return "Activo"
        if (banUntil == null || banUntil <= 0) return "Baneado Permanentemente"
        val remaining = banUntil - System.currentTimeMillis()
        return if (remaining <= 0) {
            "Baneo expirado"
        } else {
            val minutes = remaining / 60000
            if (minutes < 60) {
                "Baneado por $minutes min restantes"
            } else {
                val hours = minutes / 60
                "Baneado por $hours horas restantes"
            }
        }
    }

    fun isCurrentlyBanned(): Boolean {
        if (!isBanned) return false
        val until = banUntil ?: return true // null is permanent
        return until > System.currentTimeMillis()
    }
}

@Entity(tableName = "live_streams")
data class LiveStream(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hostUsername: String,
    val title: String,
    val viewerCount: Int = 0,
    val likeCount: Int = 0,
    val isActive: Boolean = true,
    val streamStyle: Int = 0 // Represents background style: 0=Neon, 1=Disco, 2=Abstract, 3=Ocean
)

@Entity(tableName = "comments")
data class LiveComment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val liveStreamId: Long,
    val username: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSystemMsg: Boolean = false // Special TikTok banner messages like "Manuel liked the live"
)
