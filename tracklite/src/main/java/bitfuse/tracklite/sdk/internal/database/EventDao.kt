package bitfuse.tracklite.sdk.internal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface EventDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(event: EventEntity)

    @Query(
        """
        SELECT * FROM events
        WHERE status = :status
        ORDER BY timestamp ASC, id ASC
        LIMIT :limit
        """,
    )
    suspend fun getEventsByStatus(status: EventStatus, limit: Int): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getEvent(id: String): EventEntity?

    @Query("SELECT * FROM events ORDER BY timestamp ASC, id ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Query(
        """
        SELECT * FROM events
        WHERE status = :status
        ORDER BY timestamp ASC, id ASC
        """,
    )
    fun observeEventsByStatus(status: EventStatus): Flow<List<EventEntity>>

    @Query("SELECT COUNT(*) FROM events WHERE status = :status")
    fun observeCountByStatus(status: EventStatus): Flow<Int>

    @Query(
        """
        SELECT
            COUNT(*) AS totalCount,
            COALESCE(SUM(CASE WHEN status = :pendingStatus THEN 1 ELSE 0 END), 0) AS pendingCount,
            COALESCE(SUM(CASE WHEN status = :sendingStatus THEN 1 ELSE 0 END), 0) AS sendingCount,
            COALESCE(SUM(CASE WHEN status = :sentStatus THEN 1 ELSE 0 END), 0) AS sentCount,
            COALESCE(SUM(CASE WHEN status = :failedStatus THEN 1 ELSE 0 END), 0) AS failedCount
        FROM events
        """,
    )
    fun observeStatistics(
        pendingStatus: EventStatus = EventStatus.PENDING,
        sendingStatus: EventStatus = EventStatus.SENDING,
        sentStatus: EventStatus = EventStatus.SENT,
        failedStatus: EventStatus = EventStatus.FAILED,
    ): Flow<EventStatisticsEntity>

    @Query("UPDATE events SET status = :status WHERE id IN (:ids)")
    suspend fun updateStatus(ids: List<String>, status: EventStatus): Int

    @Query(
        """
        UPDATE events
        SET status = :status, retryCount = retryCount + 1
        WHERE id IN (:ids)
        """,
    )
    suspend fun markFailed(ids: List<String>, status: EventStatus = EventStatus.FAILED): Int

    @Query(
        """
        UPDATE events
        SET status = :pendingStatus
        WHERE status = :failedStatus AND retryCount < :maxRetryCount
        """,
    )
    suspend fun retryFailedEvents(
        maxRetryCount: Int,
        failedStatus: EventStatus = EventStatus.FAILED,
        pendingStatus: EventStatus = EventStatus.PENDING,
    ): Int

    @Query(
        """
        SELECT COUNT(*) FROM events
        WHERE status = :failedStatus AND retryCount < :maxRetryCount
        """,
    )
    suspend fun countRetryableFailedEvents(
        maxRetryCount: Int,
        failedStatus: EventStatus = EventStatus.FAILED,
    ): Int

    @Query(
        """
        UPDATE events
        SET status = :pendingStatus
        WHERE status = :sendingStatus
        """,
    )
    suspend fun recoverSendingEvents(
        sendingStatus: EventStatus = EventStatus.SENDING,
        pendingStatus: EventStatus = EventStatus.PENDING,
    ): Int

    @Query("DELETE FROM events")
    suspend fun deleteAll()
}
