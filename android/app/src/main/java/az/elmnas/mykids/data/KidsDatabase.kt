package az.elmnas.mykids.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface ChildDao {
    @Query("SELECT * FROM children ORDER BY birthDay, id")
    fun observeAll(): Flow<List<Child>>

    @Query("SELECT * FROM children ORDER BY birthDay, id")
    suspend fun all(): List<Child>

    @Query("SELECT * FROM children WHERE id = :id")
    suspend fun get(id: Long): Child?

    @Insert
    suspend fun insert(c: Child): Long

    @Update
    suspend fun update(c: Child)

    @Delete
    suspend fun delete(c: Child)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Child>)

    @Query("DELETE FROM children")
    suspend fun clear()
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements WHERE childId = :childId ORDER BY day DESC, id DESC")
    fun observe(childId: Long): Flow<List<Measurement>>

    @Query("SELECT * FROM measurements ORDER BY day DESC, id DESC")
    suspend fun all(): List<Measurement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(m: Measurement): Long

    @Delete
    suspend fun delete(m: Measurement)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Measurement>)
}

@Dao
interface VaccinationDao {
    @Query("SELECT * FROM vaccinations WHERE childId = :childId ORDER BY COALESCE(doneDay, plannedDay), id")
    fun observe(childId: Long): Flow<List<Vaccination>>

    @Query("SELECT * FROM vaccinations ORDER BY COALESCE(doneDay, plannedDay), id")
    fun observeAll(): Flow<List<Vaccination>>

    @Query("SELECT * FROM vaccinations ORDER BY COALESCE(doneDay, plannedDay), id")
    suspend fun all(): List<Vaccination>

    @Query("SELECT * FROM vaccinations WHERE id = :id")
    suspend fun get(id: Long): Vaccination?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(v: Vaccination): Long

    @Delete
    suspend fun delete(v: Vaccination)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Vaccination>)
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits WHERE childId = :childId ORDER BY time DESC")
    fun observe(childId: Long): Flow<List<Visit>>

    @Query("SELECT * FROM visits ORDER BY time DESC")
    suspend fun all(): List<Visit>

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun get(id: Long): Visit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(v: Visit): Long

    @Delete
    suspend fun delete(v: Visit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Visit>)
}

@Dao
interface IllnessDao {
    @Query("SELECT * FROM illnesses WHERE childId = :childId ORDER BY startDay DESC, id DESC")
    fun observe(childId: Long): Flow<List<Illness>>

    @Query("SELECT * FROM illnesses ORDER BY startDay DESC, id DESC")
    suspend fun all(): List<Illness>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(i: Illness): Long

    @Delete
    suspend fun delete(i: Illness)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Illness>)
}

@Dao
interface MomentDao {
    @Query("SELECT * FROM moments WHERE childId = :childId ORDER BY day DESC, id DESC")
    fun observe(childId: Long): Flow<List<Moment>>

    @Query("SELECT * FROM moments ORDER BY day DESC, id DESC")
    suspend fun all(): List<Moment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(m: Moment): Long

    @Delete
    suspend fun delete(m: Moment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Moment>)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities WHERE childId = :childId ORDER BY name COLLATE NOCASE, id")
    fun observe(childId: Long): Flow<List<Activity>>

    @Query("SELECT * FROM activities ORDER BY id")
    suspend fun all(): List<Activity>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun get(id: Long): Activity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(a: Activity): Long

    @Delete
    suspend fun delete(a: Activity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Activity>)
}

@Dao
interface AttendanceDao {
    /** Все отметки занятий ребёнка, новые сверху. */
    @Query(
        "SELECT attendance.* FROM attendance JOIN activities ON attendance.activityId = activities.id " +
            "WHERE activities.childId = :childId ORDER BY attendance.day DESC, attendance.id DESC",
    )
    fun observeForChild(childId: Long): Flow<List<Attendance>>

    @Query("SELECT * FROM attendance ORDER BY day, id")
    suspend fun all(): List<Attendance>

    @Query("SELECT * FROM attendance WHERE activityId = :activityId AND day = :day LIMIT 1")
    suspend fun find(activityId: Long, day: Long): Attendance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(a: Attendance): Long

    @Delete
    suspend fun delete(a: Attendance)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Attendance>)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY day DESC, id DESC")
    fun observeAll(): Flow<List<Payment>>

    @Query("SELECT * FROM payments ORDER BY day, id")
    suspend fun all(): List<Payment>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: Payment): Long

    @Delete
    suspend fun delete(p: Payment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Payment>)
}

@Dao
interface SchoolLessonDao {
    @Query("SELECT * FROM school_lessons WHERE childId = :childId ORDER BY dayOfWeek, number, id")
    fun observe(childId: Long): Flow<List<SchoolLesson>>

    @Query("SELECT * FROM school_lessons ORDER BY childId, dayOfWeek, number, id")
    suspend fun all(): List<SchoolLesson>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(l: SchoolLesson): Long

    @Delete
    suspend fun delete(l: SchoolLesson)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<SchoolLesson>)
}

@Dao
interface HomeworkDao {
    @Query("SELECT * FROM homework WHERE childId = :childId ORDER BY dueDay, id")
    fun observe(childId: Long): Flow<List<Homework>>

    @Query("SELECT * FROM homework ORDER BY dueDay, id")
    suspend fun all(): List<Homework>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(h: Homework): Long

    @Delete
    suspend fun delete(h: Homework)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Homework>)
}

@Dao
interface GradeDao {
    @Query("SELECT * FROM grades WHERE childId = :childId ORDER BY day DESC, id DESC")
    fun observe(childId: Long): Flow<List<Grade>>

    @Query("SELECT * FROM grades ORDER BY day, id")
    suspend fun all(): List<Grade>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(g: Grade): Long

    @Delete
    suspend fun delete(g: Grade)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Grade>)
}

@Database(
    entities = [
        Child::class, Measurement::class, Vaccination::class, Visit::class, Illness::class, Moment::class,
        Activity::class, Attendance::class, Payment::class,
        SchoolLesson::class, Homework::class, Grade::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class KidsDatabase : RoomDatabase() {
    abstract fun children(): ChildDao
    abstract fun measurements(): MeasurementDao
    abstract fun vaccinations(): VaccinationDao
    abstract fun visits(): VisitDao
    abstract fun illnesses(): IllnessDao
    abstract fun moments(): MomentDao
    abstract fun activities(): ActivityDao
    abstract fun attendance(): AttendanceDao
    abstract fun payments(): PaymentDao
    abstract fun lessons(): SchoolLessonDao
    abstract fun homework(): HomeworkDao
    abstract fun grades(): GradeDao

    companion object {
        /** 1.0.4: доп. занятия и посещения — новые таблицы, старые данные не трогаются. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `activities` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`childId` INTEGER NOT NULL, `name` TEXT NOT NULL, `days` INTEGER NOT NULL, " +
                        "`minuteOfDay` INTEGER NOT NULL, `payType` INTEGER NOT NULL, `payDay` INTEGER NOT NULL, " +
                        "`lessons` INTEGER NOT NULL, `shiftOnMiss` INTEGER NOT NULL, `paidFrom` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`childId`) REFERENCES `children`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_childId` ON `activities` (`childId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attendance` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`activityId` INTEGER NOT NULL, `day` INTEGER NOT NULL, `attended` INTEGER NOT NULL, " +
                        "`comment` TEXT NOT NULL, " +
                        "FOREIGN KEY(`activityId`) REFERENCES `activities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_activityId` ON `attendance` (`activityId`)")
            }
        }

        /** 1.0.5: время по дням, сумма и «бесплатно»; прежнее время остаётся началом для всех дней. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `activities` ADD COLUMN `times` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `activities` ADD COLUMN `price` REAL")
                db.execSQL("ALTER TABLE `activities` ADD COLUMN `free` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** 1.0.8: оплаты для отчёта по расходам — новая таблица, старые данные не трогаются. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `payments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`childId` INTEGER NOT NULL, `activityId` INTEGER NOT NULL, `name` TEXT NOT NULL, " +
                        "`day` INTEGER NOT NULL, `amount` REAL, " +
                        "FOREIGN KEY(`childId`) REFERENCES `children`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_childId` ON `payments` (`childId`)")
            }
        }

        /** 1.0.9: размер обуви и одежды у замера — новые столбцы, старые замеры остаются без размеров. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `measurements` ADD COLUMN `shoeSize` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `measurements` ADD COLUMN `clothesSize` TEXT NOT NULL DEFAULT ''")
            }
        }

        /** 1.1.0: школа — расписание уроков, домашка, оценки; новые таблицы, старые данные не трогаются. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `school_lessons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`childId` INTEGER NOT NULL, `dayOfWeek` INTEGER NOT NULL, `number` INTEGER NOT NULL, " +
                        "`subject` TEXT NOT NULL, `startMinute` INTEGER, `endMinute` INTEGER, `note` TEXT NOT NULL, " +
                        "FOREIGN KEY(`childId`) REFERENCES `children`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_school_lessons_childId` ON `school_lessons` (`childId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `homework` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`childId` INTEGER NOT NULL, `subject` TEXT NOT NULL, `dueDay` INTEGER NOT NULL, " +
                        "`text` TEXT NOT NULL, `done` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`childId`) REFERENCES `children`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_homework_childId` ON `homework` (`childId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `grades` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`childId` INTEGER NOT NULL, `subject` TEXT NOT NULL, `day` INTEGER NOT NULL, " +
                        "`value` TEXT NOT NULL, `note` TEXT NOT NULL, " +
                        "FOREIGN KEY(`childId`) REFERENCES `children`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_grades_childId` ON `grades` (`childId`)")
            }
        }

        fun create(ctx: Context): KidsDatabase =
            Room.databaseBuilder(ctx, KidsDatabase::class.java, "mykids.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
    }
}
