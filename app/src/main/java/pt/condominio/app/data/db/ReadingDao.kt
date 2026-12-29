package pt.condominio.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pt.condominio.app.data.model.Reading

@Dao
interface ReadingDao {

    @Query("SELECT * FROM readings ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<Reading>>

    @Query("SELECT * FROM readings ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getAll(): List<Reading>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reading: Reading): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(readings: List<Reading>)

    @Update
    suspend fun update(reading: Reading)

    @Delete
    suspend fun delete(reading: Reading)

    @Query("DELETE FROM readings")
    suspend fun deleteAll()
}
