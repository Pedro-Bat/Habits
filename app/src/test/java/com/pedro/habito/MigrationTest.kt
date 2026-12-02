package com.pedro.habito

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pedro.habito.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Garante que atualizar o app da versão 1 do banco para a 2 mantém todos os dados. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    @Test fun v1ToV2KeepsData() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test.db"
        ctx.deleteDatabase(name)
        val file = ctx.getDatabasePath(name).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            // Esquema exatamente como a versão 1 (gerado pelo Room)
            db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `emoji` TEXT NOT NULL, `identity` TEXT NOT NULL, `cue` TEXT NOT NULL, `location` TEXT NOT NULL, `miniVersion` TEXT NOT NULL, `reward` TEXT NOT NULL, `daysMask` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderHour` INTEGER NOT NULL, `reminderMinute` INTEGER NOT NULL, `color` INTEGER NOT NULL, `createdDay` INTEGER NOT NULL, `freezes` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `checkins` (`habitId` INTEGER NOT NULL, `day` INTEGER NOT NULL, `type` INTEGER NOT NULL, `mood` INTEGER NOT NULL, `note` TEXT NOT NULL, `xp` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `day`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("INSERT INTO habits VALUES (1,'Ler','📚','lê','Depois do jantar','sala','1 página','',127,1,22,0,4294932506,20000,2,0,0)")
            db.execSQL("INSERT INTO checkins VALUES (1,20001,0,4,'boa',15,0)")
            db.execSQL("INSERT INTO checkins VALUES (1,20002,1,0,'',6,0)")
            db.execSQL("INSERT INTO achievements VALUES ('FIRST_STEP',0)")
            db.version = 1
        }

        val room = Room.databaseBuilder(ctx, AppDatabase::class.java, name)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        val dao = room.dao()
        val h = dao.all().single()
        assertEquals("Ler", h.name)
        assertEquals(2, h.freezes)
        assertEquals(1, h.targetPerDay)
        assertEquals(listOf(22 to 0), h.times())
        val cs = dao.checkins().sortedBy { it.day }
        assertEquals(2, cs.size)
        assertEquals("boa", cs[0].note)
        assertEquals(1, cs[0].count)
        assertEquals(1, dao.achievements().size)
        room.close()
    }
}
