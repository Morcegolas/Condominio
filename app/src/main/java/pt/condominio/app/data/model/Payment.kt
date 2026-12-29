package pt.condominio.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

const val KIND_CONDOMINIO = 0
const val KIND_LUZ = 1

/** Uma parcela de extras de um pagamento (ex.: Impermeabilização 11/14 — 158,72 €). */
data class ExtraItem(
    val name: String = "",
    val amountCents: Long = 0L,
)

@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val amountCents: Long = 0L,
    val paid: Boolean = true,
    /** Primeiro mês coberto, AAAAMM. */
    val monthFrom: Int = 0,
    /** Último mês coberto, AAAAMM. */
    val monthTo: Int = 0,
    val note: String = "",
    val attachmentPath: String? = null,
    /** 0 = condomínio, 1 = luz da garagem. */
    val kind: Int = KIND_CONDOMINIO,
    /** Leitura do contador (kWh) no momento do pagamento, quando existe. */
    val kwh: Int? = null,
    /**
     * Parte do valor que corresponde a extras (obras, seguros, desvios…).
     * null = não indicado: a app calcula pela nota e pela quota normal do ano.
     * Mantido por compatibilidade; o detalhe por item está em [extras].
     */
    val extrasCents: Long? = null,
    /** Extras detalhados: cada despesa com o seu valor. */
    val extras: List<ExtraItem>? = null,
)

val Payment.date: LocalDate
    get() = LocalDate.ofEpochDay(dateEpochDay)
