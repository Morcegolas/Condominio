package pt.condominio.app.data.db

import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject
import pt.condominio.app.data.model.ExtraItem

/** Converte a lista de extras do pagamento para/de JSON (coluna `extras`). */
class Converters {

    @TypeConverter
    fun fromExtras(extras: List<ExtraItem>?): String? {
        if (extras == null) return null
        val array = JSONArray()
        extras.forEach { item ->
            array.put(JSONObject().put("name", item.name).put("amountCents", item.amountCents))
        }
        return array.toString()
    }

    @TypeConverter
    fun toExtras(json: String?): List<ExtraItem>? {
        if (json.isNullOrBlank()) return null
        return try {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                ExtraItem(obj.optString("name"), obj.optLong("amountCents"))
            }
        } catch (_: Exception) {
            null
        }
    }
}
