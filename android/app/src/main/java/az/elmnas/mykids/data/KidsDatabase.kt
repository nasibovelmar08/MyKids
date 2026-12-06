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

@Database(
    entities = [Child::class, Measurement::class, Vaccination::class, Visit::class, Illness::class, Moment::class],
    version = 1,
    exportSchema = true,
)
abstract class KidsDatabase : RoomDatabase() {
    abstract fun children(): ChildDao
    abstract fun measurements(): MeasurementDao
    abstract fun vaccinations(): VaccinationDao
    abstract fun visits(): VisitDao
    abstract fun illnesses(): IllnessDao
    abstract fun moments(): MomentDao

    companion object {
        fun create(ctx: Context): KidsDatabase =
            Room.databaseBuilder(ctx, KidsDatabase::class.java, "mykids.db").build()
    }
}
