package az.elmnas.mykids.data

import java.time.LocalDate

/**
 * Национальный календарь профилактических прививок Азербайджана
 * (Минздрав АР, «Profilaktik peyvəndlərin təqvimi», 2022).
 * Пользователь может менять даты, удалять и добавлять свои прививки.
 */
object VaccineSchedule {
    const val HEPB = "hepb"
    const val BCG = "bcg"
    const val PENTA = "penta"
    const val OPV = "opv"
    const val IPV = "ipv"
    const val PCV = "pcv"
    const val MMR = "mmr"
    const val DTP = "dtp"
    const val DT = "dt"

    const val BOOSTER = -1

    data class Item(val ageMonths: Int, val code: String, val dose: Int)

    val AZ: List<Item> = listOf(
        Item(0, HEPB, 0),
        Item(0, BCG, 0),
        Item(2, PENTA, 1), Item(2, OPV, 1), Item(2, PCV, 1),
        Item(3, PENTA, 2), Item(3, OPV, 2), Item(3, IPV, 1),
        Item(4, PENTA, 3), Item(4, OPV, 3), Item(4, PCV, 2),
        Item(6, IPV, 2), Item(6, PCV, 3),
        Item(12, MMR, 1),
        Item(18, DTP, BOOSTER), Item(18, OPV, BOOSTER),
        Item(72, MMR, 2), Item(72, DT, BOOSTER),
    )

    /** Плановые прививки для ребёнка с датой рождения [birthDay] (epochDay). */
    fun planFor(childId: Long, birthDay: Long): List<Vaccination> {
        val birth = LocalDate.ofEpochDay(birthDay)
        return AZ.map {
            Vaccination(
                childId = childId,
                code = it.code,
                dose = it.dose,
                plannedDay = birth.plusMonths(it.ageMonths.toLong()).toEpochDay(),
            )
        }
    }

    /** Сдвигает плановые даты несделанных прививок из календаря после смены даты рождения. */
    fun shiftPlanned(list: List<Vaccination>, oldBirth: Long, newBirth: Long): List<Vaccination> {
        val delta = newBirth - oldBirth
        if (delta == 0L) return emptyList()
        return list.filter { it.doneDay == null && it.code.isNotEmpty() && it.plannedDay != null }
            .map { it.copy(plannedDay = it.plannedDay!! + delta) }
    }
}

enum class VaccineState { DONE, OVERDUE, SOON, PLANNED }

object VaccineStatus {
    const val SOON_DAYS = 14

    fun of(v: Vaccination, today: Long): VaccineState = when {
        v.doneDay != null -> VaccineState.DONE
        v.plannedDay == null -> VaccineState.PLANNED
        v.plannedDay < today -> VaccineState.OVERDUE
        v.plannedDay - today <= SOON_DAYS -> VaccineState.SOON
        else -> VaccineState.PLANNED
    }

    /** Ближайшая несделанная прививка (сначала просроченные). */
    fun next(list: List<Vaccination>): Vaccination? =
        list.filter { it.doneDay == null && it.plannedDay != null }.minByOrNull { it.plannedDay!! }
}
