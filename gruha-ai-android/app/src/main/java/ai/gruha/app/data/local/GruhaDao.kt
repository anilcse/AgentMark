package ai.gruha.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GruhaDao {
    @Query("SELECT * FROM projects ORDER BY createdAtEpochMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProject(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeProject(id: String): Flow<ProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("SELECT * FROM designs WHERE projectId = :projectId LIMIT 1")
    suspend fun getDesignForProject(projectId: String): DesignEntity?

    @Query("SELECT * FROM designs WHERE projectId = :projectId LIMIT 1")
    fun observeDesign(projectId: String): Flow<DesignEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDesign(design: DesignEntity)
}
