package com.pirlruc.finsilo.data.local

import android.app.Application
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class SchemaMigrationTest {
    @get:Rule
    val helper: MigrationTestHelper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            FinsiloDatabase::class.java,
            listOf(FinsiloDatabase.DropUnreadNavRebuildColumns()),
        )

    @Test
    fun migratesExportedSchemasFrom2To11() {
        helper.createDatabase("finsilo-migrate", 2).close()
        helper.runMigrationsAndValidate(
            "finsilo-migrate",
            11,
            true,
            FinsiloDatabase.MIGRATION_1_2,
        )
    }
}
