package pt.condominio.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "readings")
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val kwh: Int = 0,
    val photoPath: String? = null,
    val email: String = "",
    val message: String = "",
    val sent: Boolean = false,
)

val Reading.date: LocalDate
    get() = LocalDate.ofEpochDay(dateEpochDay)
