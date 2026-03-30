package ai.gruha.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val type: String,
    val createdAtEpochMs: Long,
    val status: String,
    val title: String? = null,
    val remoteId: String? = null,
)
