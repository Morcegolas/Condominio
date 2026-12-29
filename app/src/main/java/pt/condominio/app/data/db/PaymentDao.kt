package pt.condominio.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pt.condominio.app.data.model.Payment

@Dao
interface PaymentDao {

    @Query("SELECT * FROM payments ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY dateEpochDay DESC, id DESC")
    suspend fun getAll(): List<Payment>

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getById(id: Long): Payment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: Payment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<Payment>)

    @Update
    suspend fun update(payment: Payment)

    @Delete
    suspend fun delete(payment: Payment)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()

    @Query("DELETE FROM payments WHERE kind = :kind")
    suspend fun deleteByKind(kind: Int)
}
