package de.connect2x.trixnity.client.store.repository.room

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import de.connect2x.trixnity.client.store.TimelineEventRelation
import de.connect2x.trixnity.client.store.repository.TimelineEventRelationKey
import de.connect2x.trixnity.client.store.repository.TimelineEventRelationRepository
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.events.m.RelationType
import de.connect2x.trixnity.utils.ReadTransaction
import de.connect2x.trixnity.utils.WriteTransaction

@Entity(
    tableName = "TimelineEventRelation",
    primaryKeys = ["roomId", "relatedEventId", "relationType", "eventId"],
    indices = [Index(value = ["roomId", "eventId"])],
)
data class RoomTimelineEventRelation(
    val roomId: RoomId,
    val eventId: EventId,
    val relationType: RelationType,
    val relatedEventId: EventId,
)

@Dao
interface TimelineEventRelationDao {
    @Query(
        """
        SELECT * FROM TimelineEventRelation
        WHERE relatedEventId = :relatedEventId
        AND roomId = :roomId
        AND relationType = :relationType
        """
    )
    suspend fun get(
        relatedEventId: EventId,
        roomId: RoomId,
        relationType: RelationType,
    ): List<RoomTimelineEventRelation>

    @Query(
        """
        SELECT * FROM TimelineEventRelation
        WHERE relatedEventId = :relatedEventId
        AND roomId = :roomId
        AND relationType = :relationType
        AND eventId = :eventId
        """
    )
    suspend fun get(
        relatedEventId: EventId,
        roomId: RoomId,
        relationType: RelationType,
        eventId: EventId,
    ): RoomTimelineEventRelation?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(entity: RoomTimelineEventRelation)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(entities: List<RoomTimelineEventRelation>)

    @Query(
        """
        DELETE FROM TimelineEventRelation
        WHERE roomId = :roomId
        """
    )
    suspend fun delete(roomId: RoomId)

    @Query(
        """
        DELETE FROM TimelineEventRelation
        WHERE relatedEventId = :relatedEventId
        AND roomId = :roomId
        """
    )
    suspend fun delete(relatedEventId: EventId, roomId: RoomId)

    @Query(
        """
        DELETE FROM TimelineEventRelation
        WHERE relatedEventId = :relatedEventId
        AND roomId = :roomId
        AND relationType = :relationType
        AND eventId = :eventId
        """
    )
    suspend fun delete(relatedEventId: EventId, roomId: RoomId, relationType: RelationType, eventId: EventId)

    @Query("DELETE FROM TimelineEventRelation") suspend fun deleteAll()
}

internal class RoomTimelineEventRelationRepository(db: TrixnityRoomDatabase) : TimelineEventRelationRepository {

    private val dao = db.timelineEventRelation()

    context(transaction: ReadTransaction)
    override suspend fun get(firstKey: TimelineEventRelationKey): Map<EventId, TimelineEventRelation> =
        dao.get(firstKey.relatedEventId, firstKey.roomId, firstKey.relationType).associate {
            it.eventId to
                TimelineEventRelation(
                    roomId = it.roomId,
                    eventId = it.eventId,
                    relationType = it.relationType,
                    relatedEventId = it.relatedEventId,
                )
        }

    context(transaction: WriteTransaction)
    override suspend fun deleteByRoomId(roomId: RoomId) = dao.delete(roomId)

    context(transaction: ReadTransaction)
    override suspend fun get(firstKey: TimelineEventRelationKey, secondKey: EventId): TimelineEventRelation? =
        dao.get(firstKey.relatedEventId, firstKey.roomId, firstKey.relationType, secondKey)?.let {
            TimelineEventRelation(
                roomId = firstKey.roomId,
                eventId = it.eventId,
                relationType = it.relationType,
                relatedEventId = it.relatedEventId,
            )
        }

    context(transaction: WriteTransaction)
    override suspend fun save(firstKey: TimelineEventRelationKey, secondKey: EventId, value: TimelineEventRelation) =
        dao.insert(
            RoomTimelineEventRelation(
                roomId = value.roomId,
                eventId = value.eventId,
                relationType = value.relationType,
                relatedEventId = value.relatedEventId,
            )
        )

    context(transaction: WriteTransaction)
    override suspend fun delete(firstKey: TimelineEventRelationKey, secondKey: EventId) =
        dao.delete(firstKey.relatedEventId, firstKey.roomId, firstKey.relationType, secondKey)

    context(transaction: WriteTransaction)
    override suspend fun deleteAll() = dao.deleteAll()
}
