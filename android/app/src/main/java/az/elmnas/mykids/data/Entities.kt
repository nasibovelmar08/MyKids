package az.elmnas.mykids.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Даты (день) хранятся как epochDay (LocalDate.toEpochDay), время визита — как миллисекунды. */

@Entity(tableName = "children")
data class Child(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val birthDay: Long,
    /** 0 — мальчик, 1 — девочка. */
    val sex: Int,
    val photo: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val isGirl: Boolean get() = sex == 1
}

@Entity(
    tableName = "measurements",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val day: Long,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val headCm: Double? = null,
    val note: String = "",
    /** 1.0.9: размер обуви и одежды на дату замера — как пишет родитель («28», «110», «4–5 лет»); пусто — не указан. */
    @ColumnInfo(defaultValue = "''") val shoeSize: String = "",
    @ColumnInfo(defaultValue = "''") val clothesSize: String = "",
)

@Entity(
    tableName = "vaccinations",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Vaccination(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    /** Код прививки из календаря ([VaccineSchedule]); пусто — своя прививка с названием [title]. */
    val code: String = "",
    val title: String = "",
    /** Номер дозы: 0 — без номера, -1 — ревакцинация. */
    val dose: Int = 0,
    val plannedDay: Long? = null,
    val doneDay: Long? = null,
    val batch: String = "",
    val place: String = "",
    val reaction: String = "",
    val note: String = "",
)

@Entity(
    tableName = "visits",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Visit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val time: Long,
    val doctor: String = "",
    val specialty: String = "",
    val reason: String = "",
    val result: String = "",
    val photo: String? = null,
    /** Напомнить за N минут (0 — не напоминать). */
    val remindMinutes: Int = 0,
)

@Entity(
    tableName = "illnesses",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Illness(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val name: String,
    val startDay: Long,
    val endDay: Long? = null,
    val maxTemp: Double? = null,
    val medicines: String = "",
    val note: String = "",
)

@Entity(
    tableName = "moments",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Moment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val day: Long,
    val title: String,
    val note: String = "",
    val photo: String? = null,
)
