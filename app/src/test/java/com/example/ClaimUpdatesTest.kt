package com.example

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ClaimEntity
import com.example.ui.ClaimViewModel
import com.example.ui.formatDateDisplay
import com.example.ui.parseManualDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClaimUpdatesTest {

    @Test
    fun `parseManualDate supports valid formats and rejects invalid dates`() {
        val slashMillis = parseManualDate("29/11/2026")
        assertNotNull(slashMillis)
        assertEquals("29/11/2026", formatDateDisplay(slashMillis!!))

        val dashMillis = parseManualDate("05-08-2026")
        assertNotNull(dashMillis)
        assertEquals("05/08/2026", formatDateDisplay(dashMillis!!))

        val compactMillis = parseManualDate("29112026")
        assertNotNull(compactMillis)
        assertEquals("29/11/2026", formatDateDisplay(compactMillis!!))

        val singleDigitMillis = parseManualDate("5/8/2026")
        assertNotNull(singleDigitMillis)
        assertEquals("05/08/2026", formatDateDisplay(singleDigitMillis!!))

        assertNull(parseManualDate("31/02/2026"))
        assertNull(parseManualDate("29/11/26"))
        assertNull(parseManualDate(""))
        assertNull(parseManualDate("abc"))
    }

    @Test
    fun `createNewClaim includes company initials and increments preserving existing claims`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.deleteDatabase("rendiciones_database")

        val db = AppDatabase.getDatabase(app)
        val dao = db.claimDao()

        // Insert a legacy-format claim saved from a previous app version
        dao.insertClaim(
            ClaimEntity(
                claimNumber = "REND-AS-0001",
                title = "Rendición Antigua",
                employeeName = "Alexis Silva",
                costCenter = "Antko",
                department = "Operaciones"
            )
        )

        val viewModel = ClaimViewModel(app)
        val latch = CountDownLatch(1)
        var createdId = -1L

        viewModel.createNewClaim(
            title = "Rendición Nueva",
            employeeName = "Alexis Silva",
            costCenter = "Antko",
            department = "Operaciones",
            onCreated = { id ->
                createdId = id
                latch.countDown()
            }
        )

        assertTrue(latch.await(5, TimeUnit.SECONDS))
        val created = dao.getClaimWithItemsByIdSuspend(createdId)
        assertNotNull(created)
        assertEquals("REND-AS-ANTKO-002", created!!.claim.claimNumber)

        // Legacy claim is still intact
        val legacy = dao.getClaimByNumberSuspend("REND-AS-0001")
        assertNotNull(legacy)

        db.close()
    }

    @Test
    fun `upgrading database from version 1 to version 3 preserves saved claims and items`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dbFile = app.getDatabasePath("rendiciones_database")
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        // Simulate a v1 database created by an older version of the app
        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `rendiciones` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `claimNumber` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `employeeName` TEXT NOT NULL,
                `costCenter` TEXT NOT NULL,
                `department` TEXT NOT NULL,
                `dateMillis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `gastos` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `claimId` INTEGER NOT NULL,
                `category` TEXT NOT NULL,
                `supplier` TEXT NOT NULL,
                `docType` TEXT NOT NULL,
                `docNumber` TEXT NOT NULL,
                `dateMillis` INTEGER NOT NULL,
                `amount` REAL NOT NULL,
                FOREIGN KEY(`claimId`) REFERENCES `rendiciones`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        rawDb.execSQL("CREATE INDEX IF NOT EXISTS `index_gastos_claimId` ON `gastos` (`claimId`)")
        rawDb.execSQL(
            "INSERT INTO rendiciones (id, claimNumber, title, employeeName, costCenter, department, dateMillis) " +
                "VALUES (10, 'REND-AS-0001', 'Viaje Guardado', 'Alexis Silva', 'Antko', 'Ventas', 1700000000000)"
        )
        rawDb.execSQL(
            "INSERT INTO gastos (id, claimId, category, supplier, docType, docNumber, dateMillis, amount) " +
                "VALUES (20, 10, 'Alimentación', 'Restaurant Sur', 'Boleta', 'B-123', 1700000000000, 15000.0)"
        )
        rawDb.version = 1
        rawDb.close()

        // Open with Room AppDatabase (via MIGRATION_1_3)
        // Reset singleton via reflection or use Room directly with getDatabase after clearing INSTANCE
        val field = AppDatabase.Companion::class.java.getDeclaredField("INSTANCE")
        field.isAccessible = true
        field.set(AppDatabase.Companion, null)

        val migratedDb = AppDatabase.getDatabase(app)
        val claims = migratedDb.claimDao().getAllClaimsWithItems().first()
        assertEquals(1, claims.size)
        assertEquals("REND-AS-0001", claims[0].claim.claimNumber)
        assertEquals("Viaje Guardado", claims[0].claim.title)
        assertEquals(1, claims[0].items.size)
        assertEquals(15000.0, claims[0].items[0].amount, 0.01)

        migratedDb.close()
    }
}
