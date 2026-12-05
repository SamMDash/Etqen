package com.ethiopicos.etqen

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.ethiopicos.etqen.data.appointment.AppointmentEntity
import com.ethiopicos.etqen.data.appointment.EtqenDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppointmentDatabaseTest {
    private lateinit var database: EtqenDatabase

    @Before
    fun createDatabase() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, EtqenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun insertsObservesAndOrdersAppointments() = runBlocking {
        val dao = database.appointmentDao()
        dao.upsert(AppointmentEntity("later", "Later", 100L, 4, null, 500L))
        dao.upsert(AppointmentEntity("sooner", "Sooner", 100L, 2, 3, 300L))

        val appointments = dao.observeAll().first()
        assertEquals(listOf("sooner", "later"), appointments.map { it.id })
        assertEquals("Sooner", appointments.first().title)
    }

    @Test
    fun upsertReplacesAnExistingAppointmentAndDeleteRemovesIt() = runBlocking {
        val dao = database.appointmentDao()
        dao.upsert(AppointmentEntity("one", "Original", 100L, 2, null, 300L))
        dao.upsert(AppointmentEntity("one", "Updated", 100L, 3, 5, 400L))

        assertEquals(1, dao.count())
        assertEquals("Updated", dao.observeAll().first().single().title)
        dao.deleteById("one")
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun timedRecurringAppointmentAndCompletionStatePersist() = runBlocking {
        val dao = database.appointmentDao()
        dao.upsert(
            AppointmentEntity(
                id = "series",
                title = "Weekly clinic",
                referenceMillis = 100L,
                weeks = 0,
                weekday = null,
                targetMillis = 300L,
                recurrenceIntervalWeeks = 1,
                completed = false,
                timeMinutes = 9 * 60,
                durationMinutes = 45
            )
        )
        val saved = dao.observeAll().first().single()
        assertEquals(1, saved.recurrenceIntervalWeeks)
        assertEquals(9 * 60, saved.timeMinutes)
        assertEquals(45, saved.durationMinutes)
        assertEquals(false, saved.completed)

        dao.setCompleted("series", true)
        assertEquals(true, dao.observeAll().first().single().completed)
    }

    @Test
    fun appointmentReminderPreferencePersistsAndCanBeDisabled() = runBlocking {
        val dao = database.appointmentDao()
        dao.upsert(AppointmentEntity("reminder", "Clinic", 100L, 2, null, 300L, 60))
        assertEquals(60, dao.observeAll().first().single().reminderMinutesBefore)

        dao.upsert(AppointmentEntity("reminder", "Clinic", 100L, 2, null, 300L, null))
        assertEquals(null, dao.observeAll().first().single().reminderMinutesBefore)
    }

    @Test
    fun legacyImportInsertStrategyDoesNotOverwriteExistingRows() = runBlocking {
        val dao = database.appointmentDao()
        dao.upsert(AppointmentEntity("existing", "Room value", 1L, 1, null, 2L))
        dao.insertAll(
            listOf(
                AppointmentEntity("existing", "Legacy value", 1L, 1, null, 2L),
                AppointmentEntity("legacy", "Imported", 1L, 2, null, 3L)
            )
        )

        val rows = dao.observeAll().first().associateBy { it.id }
        assertEquals("Room value", rows.getValue("existing").title)
        assertEquals("Imported", rows.getValue("legacy").title)
    }
}
