package ai.gruha.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "designs",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId")],
)
data class DesignEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val imageUrlsJson: String,
    val colorPaletteJson: String,
    val synced: Boolean,
    val resultJobId: String? = null,
)
