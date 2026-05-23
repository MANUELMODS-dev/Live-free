package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<UserAccount>>

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)

    @Update
    suspend fun updateUser(user: UserAccount)

    @Delete
    suspend fun deleteUser(user: UserAccount)

    @Query("DELETE FROM users WHERE username = :username")
    suspend fun deleteUserByUsername(username: String)
}

@Dao
interface LiveStreamDao {
    @Query("SELECT * FROM live_streams WHERE isActive = 1 ORDER BY id DESC")
    fun getActiveLiveStreams(): Flow<List<LiveStream>>

    @Query("SELECT * FROM live_streams WHERE id = :id LIMIT 1")
    suspend fun getLiveStreamById(id: Long): LiveStream?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveStream(live: LiveStream): Long

    @Update
    suspend fun updateLiveStream(live: LiveStream)

    @Query("UPDATE live_streams SET isActive = 0 WHERE id = :id")
    suspend fun deactivateLiveStream(id: Long)

    @Query("DELETE FROM live_streams WHERE id = :id")
    suspend fun deleteLiveStream(id: Long)
}

@Dao
interface LiveCommentDao {
    @Query("SELECT * FROM comments WHERE liveStreamId = :liveStreamId ORDER BY timestamp ASC")
    fun getCommentsForLive(liveStreamId: Long): Flow<List<LiveComment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: LiveComment)

    @Query("DELETE FROM comments WHERE liveStreamId = :liveStreamId")
    suspend fun deleteCommentsForLive(liveStreamId: Long)
}
