package az.elmnas.mykids.data

/**
 * «Рост и размеры» (1.0.9): последние значения роста, веса и размеров и изменение с прошлого замера.
 * Порядок замеров — по дате, при одной дате по id (позже добавленный — новее).
 */
object GrowthLog {

    data class Latest<T>(val value: T, val day: Long)

    data class Summary(
        val height: Latest<Double>?,
        /** На сколько изменился рост с прошлого замера роста; null — замер один. */
        val heightDelta: Double?,
        val weight: Latest<Double>?,
        val weightDelta: Double?,
        val shoe: Latest<String>?,
        val clothes: Latest<String>?,
    )

    private val newestFirst = compareByDescending<Measurement> { it.day }.thenByDescending { it.id }

    fun summary(list: List<Measurement>): Summary {
        val o = list.sortedWith(newestFirst)
        val hs = o.mapNotNull { m -> m.heightCm?.let { Latest(it, m.day) } }
        val ws = o.mapNotNull { m -> m.weightKg?.let { Latest(it, m.day) } }
        return Summary(
            height = hs.firstOrNull(),
            heightDelta = if (hs.size >= 2) hs[0].value - hs[1].value else null,
            weight = ws.firstOrNull(),
            weightDelta = if (ws.size >= 2) ws[0].value - ws[1].value else null,
            shoe = o.firstOrNull { it.shoeSize.isNotBlank() }?.let { Latest(it.shoeSize, it.day) },
            clothes = o.firstOrNull { it.clothesSize.isNotBlank() }?.let { Latest(it.clothesSize, it.day) },
        )
    }

    /** Замеры раньше записи с днём [day] и id [id] (id 0 — новая запись: раньше неё всё, что не позже дня). */
    private fun before(list: List<Measurement>, day: Long, id: Long): List<Measurement> =
        list.filter { it.id != id && (it.day < day || (it.day == day && (id == 0L || it.id < id))) }.sortedWith(newestFirst)

    /** Прошлый замер для формы и списка. */
    fun previous(list: List<Measurement>, day: Long, id: Long): Measurement? = before(list, day, id).firstOrNull()

    data class Change(val heightCm: Double?, val weightKg: Double?)

    /** Изменение роста и веса относительно прошлых замеров этих же величин. */
    fun change(list: List<Measurement>, day: Long, id: Long, heightCm: Double?, weightKg: Double?): Change {
        val prev = before(list, day, id)
        val ph = prev.firstOrNull { it.heightCm != null }?.heightCm
        val pw = prev.firstOrNull { it.weightKg != null }?.weightKg
        return Change(
            heightCm = if (heightCm != null && ph != null) heightCm - ph else null,
            weightKg = if (weightKg != null && pw != null) weightKg - pw else null,
        )
    }
}
