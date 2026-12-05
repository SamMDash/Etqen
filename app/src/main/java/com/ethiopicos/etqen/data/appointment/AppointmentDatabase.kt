package com.ethiopicos.etqen.data.appointment

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.ethiopicos.etqen.PlannedAppointment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

@Entity(
    tableName = "appointments",
    indices = [Index(value = ["targetMillis"])]
)
data class AppointmentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val referenceMillis: Long,
    val weeks: Int,
    val weekday: Int?,
    val targetMillis: Long,
    val reminderMinutesBefore: Int? = null,
    val recurrenceIntervalWeeks: Int = 0,
    val completed: Boolean = false,
    val timeMinutes: Int? = null,
    val durationMinutes: Int = 30
)

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY completed ASC, targetMillis ASC, title COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AppointmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(appointment: AppointmentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(appointments: List<AppointmentEntity>)

    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE appointments SET completed = :completed WHERE id = :id")
    suspend fun setCompleted(id: String, completed: Boolean)

    @Query("SELECT COUNT(*) FROM appointments")
    suspend fun count(): Int

    @Query("SELECT * FROM appointments ORDER BY targetMillis ASC, id ASC")
    suspend fun getAllForBackup(): List<AppointmentEntity>

    @Query("DELETE FROM appointments")
    suspend fun deleteAll()
}

@Database(entities = [AppointmentEntity::class], version = 3, exportSchema = false)
abstract class EtqenDatabase : RoomDatabase() {
    abstract fun appointmentDao(): AppointmentDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE appointments ADD COLUMN reminderMinutesBefore INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE appointments ADD COLUMN recurrenceIntervalWeeks INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE appointments ADD COLUMN completed INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE appointments ADD COLUMN timeMinutes INTEGER")
                database.execSQL("ALTER TABLE appointments ADD COLUMN durationMinutes INTEGER NOT NULL DEFAULT 30")
            }
        }

        @Volatile private var instance: EtqenDatabase? = null

        fun get(context: Context): EtqenDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                EtqenDatabase::class.java,
                "etqen.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }
    }
}

/**
 * Room is the source of truth. The legacy JSON preference is imported exactly once,
 * and is left untouched until the Room transaction succeeds.
 */
class AppointmentRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = EtqenDatabase.get(appContext).appointmentDao()

    fun observeAll(): Flow<List<PlannedAppointment>> =
        dao.observeAll().map { rows -> rows.map(AppointmentEntity::toModel) }

    suspend fun save(appointment: PlannedAppointment) {
        require(appointment.title.length <= 120) { "Appointment title is too long" }
        require(appointment.weeks in 0..104) { "Weeks must be between 0 and 104" }
        require(appointment.weekday == null || appointment.weekday in 1..7) { "Invalid weekday" }
        require(appointment.reminderMinutesBefore == null || appointment.reminderMinutesBefore in setOf(0, 15, 60, 1440)) { "Invalid reminder interval" }
        require(appointment.recurrenceIntervalWeeks in 0..52) { "Recurrence must be between 1 and 52 weeks" }
        require(appointment.timeMinutes == null || appointment.timeMinutes in 0..1439) { "Invalid appointment time" }
        require(appointment.durationMinutes in 5..720) { "Duration must be between 5 minutes and 12 hours" }
        dao.upsert(appointment.toEntity())
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    suspend fun setCompleted(id: String, completed: Boolean) {
        dao.setCompleted(id, completed)
    }

    suspend fun importLegacyIfNeeded() {
        val preferences = appContext.getSharedPreferences("etqen", Context.MODE_PRIVATE)
        val marker = "planned_appointments_room_migrated"
        if (preferences.getBoolean(marker, false)) return

        val raw = preferences.getString("planned_appointments", "[]") ?: "[]"
        val parsed = parseLegacy(raw)
        EtqenDatabase.get(appContext).withTransaction {
            if (dao.count() == 0 && parsed.isNotEmpty()) {
                dao.insertAll(parsed.map(PlannedAppointment::toEntity))
            }
        }
        // Only mark the import complete after the Room transaction commits.
        preferences.edit().putBoolean(marker, true).commit()
    }

    private fun parseLegacy(raw: String): List<PlannedAppointment> {
        try {
            val array = JSONArray(raw)
            return (0 until array.length()).map { index ->
                val item = array.optJSONObject(index)
                    ?: throw IllegalStateException("Legacy appointment at index $index is not an object")
                val id = item.optString("id").takeIf(String::isNotBlank)
                    ?: throw IllegalStateException("Legacy appointment at index $index has no ID")
                val title = item.optString("title").take(120).ifBlank { "Appointment" }
                val referenceMillis = item.optLong("referenceMillis", Long.MIN_VALUE)
                val weeks = item.optInt("weeks", -1)
                val weekday = if (item.isNull("weekday")) null else item.optInt("weekday", -1)
                val targetMillis = item.optLong("targetMillis", Long.MIN_VALUE)
                if (referenceMillis == Long.MIN_VALUE || targetMillis == Long.MIN_VALUE ||
                    weeks !in 0..104 || (weekday != null && weekday !in 1..7)
                ) {
                    throw IllegalStateException("Legacy appointment $id contains invalid date or recurrence data")
                }
                PlannedAppointment(id, title, referenceMillis, weeks, weekday, targetMillis)
            }
        } catch (error: JSONException) {
            // Leave the migration marker unset so malformed legacy data is not silently discarded.
            throw IllegalStateException("Could not safely migrate existing appointments", error)
        }
    }
}

private fun PlannedAppointment.toEntity() = AppointmentEntity(
    id = id,
    title = title,
    referenceMillis = referenceMillis,
    weeks = weeks,
    weekday = weekday,
    targetMillis = targetMillis,
    reminderMinutesBefore = reminderMinutesBefore,
    recurrenceIntervalWeeks = recurrenceIntervalWeeks,
    completed = completed,
    timeMinutes = timeMinutes,
    durationMinutes = durationMinutes
)

private fun AppointmentEntity.toModel() = PlannedAppointment(
    id = id,
    title = title,
    referenceMillis = referenceMillis,
    weeks = weeks,
    weekday = weekday,
    targetMillis = targetMillis,
    reminderMinutesBefore = reminderMinutesBefore,
    recurrenceIntervalWeeks = recurrenceIntervalWeeks,
    completed = completed,
    timeMinutes = timeMinutes,
    durationMinutes = durationMinutes
)
