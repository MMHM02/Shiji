package com.shiji.core.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.shiji.core.data.database.ShiJiDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DatabaseUpgradeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @get:Rule
    val migrations = MigrationTestHelper(instrumentation, ShiJiDatabase::class.java)

    @Test
    fun releasedDatabaseRetainsEveryColumnAfterUpgradeAndReopen() {
        val name = "upgrade-fixture"
        val tables = listOf("food_records", "health_metrics", "user_goals", "cached_food_items", "ai_providers")
        fun snapshot(db: SupportSQLiteDatabase) = tables.associateWith { table ->
            db.query("SELECT * FROM $table ORDER BY id").use { rows ->
                buildList {
                    while (rows.moveToNext()) add(rows.columnNames.filter { it != "reportOwner" }.map { rows.getString(rows.getColumnIndexOrThrow(it)) })
                }
            }
        }

        val before = migrations.createDatabase(name, 1).use { old ->
            old.execSQL("""INSERT INTO food_records VALUES
                (42,'LUNCH','2025-12-31','12:30','面',1.5,'碗',450,18,65,10,4,'content://photo/1','CAMERA','model','备注',11,12)""")
            old.execSQL("""INSERT INTO health_metrics VALUES
                (12,'WATER',300,'ml','2025-12-31','09:00','MANUAL',NULL,13),
                (23,'WEIGHT',63.5,'kg','2025-12-31','08:00','MANUAL','早晨',14)""")
            old.execSQL("INSERT INTO user_goals VALUES (1,170,63.5,62,1920,72,240,55,'MAINTAIN',15)")
            old.execSQL("INSERT INTO cached_food_items VALUES (51,'豆腐',80,9,3,4,125,'g',5,16)")
            old.execSQL("INSERT INTO ai_providers VALUES ('test','模型','fixture-ciphertext','local',1,1,'vision','chat',17,18)")
            snapshot(old)
        }
        // Open through Room itself so its generated auto migrations and schema validation run.
        repeat(2) {
            val db = Room.databaseBuilder(instrumentation.targetContext, ShiJiDatabase::class.java, name).build()
            try {
                val sqlite = db.openHelper.writableDatabase
                assertEquals(3, sqlite.version)
                assertEquals(before, snapshot(sqlite))
            } finally {
                db.close()
            }
        }
    }
}
