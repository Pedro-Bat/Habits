package com.pedro.habito

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.pedro.habito.data.Habit
import com.pedro.habito.data.Repository
import com.pedro.habito.domain.Days
import com.pedro.habito.widget.WidgetPin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Testes ponta a ponta num emulador: marca o hábito de hoje pelo app e pelo widget,
 * tirando prints de cada passo (pasta files/shots do app).
 */
@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val repo = Repository.get(ctx)
    private val shots = File(ctx.getExternalFilesDir(null), "shots").apply { mkdirs() }

    private fun shot(name: String) {
        device.waitForIdle()
        device.takeScreenshot(File(shots, "$name.png"))
        File(shots, "$name.xml").outputStream().use { device.dumpWindowHierarchy(it) }
    }

    @Before fun setUp() = runBlocking {
        repo.db.clearAllTables()
        repo.prefs.widgetHintHidden = true
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("pm grant ${ctx.packageName} android.permission.POST_NOTIFICATIONS").close()
    }

    private fun launchApp() {
        val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        device.wait(Until.hasObject(By.pkg(ctx.packageName).depth(0)), 10_000)
        Thread.sleep(2000)
    }

    @Test fun checkInTodayFromApp() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Ler teste", emoji = "📚", createdDay = Days.today() - 3, reminderEnabled = false))
        launchApp()
        shot("01_home")
        val btn = device.wait(Until.findObject(By.desc("Marcar Ler teste")), 5000)
        Log.i("HabitoTest", "button found: ${btn != null}")
        btn?.click()
        Thread.sleep(2500)
        shot("02_after_tap")
        device.pressBack()
        Thread.sleep(800)
        shot("03_after_dialog")
        val c = repo.dao.checkin(id, Days.today())
        Log.i("HabitoTest", "checkin today after app tap: $c")
        assertNotNull("check-in de hoje pelo app não foi salvo", c)
    }

    @Test fun counterHabitFromApp() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Agua teste", emoji = "💧", createdDay = Days.today(), targetPerDay = 3, reminderEnabled = false))
        launchApp()
        val btn = device.wait(Until.findObject(By.text("+1")), 5000)
        Log.i("HabitoTest", "+1 found: ${btn != null}")
        btn?.click(); Thread.sleep(1500)
        shot("10_counter_1")
        val c = repo.dao.checkin(id, Days.today())
        Log.i("HabitoTest", "counter after tap: $c")
        assertNotNull("+1 não foi salvo", c)
    }

    @Test fun checkInTodayFromDetail() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Detalhe teste", emoji = "🔎", createdDay = Days.today() - 1, reminderEnabled = false))
        launchApp()
        device.wait(Until.findObject(By.text("Detalhe teste")), 5000)?.click()
        Thread.sleep(1500)
        shot("30_detail")
        val btn = device.wait(Until.findObject(By.text("✅ Marcar hoje")), 5000)
        Log.i("HabitoTest", "detail button found: ${btn != null}")
        btn?.click(); Thread.sleep(2000)
        shot("31_detail_after")
        assertNotNull("check-in pela tela de detalhes não foi salvo", repo.dao.checkin(id, Days.today()))
    }

    private fun pinAndConfirm(today: Boolean, habitId: Long = -1L, tag: String) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { WidgetPin.request(ctx, today = today, habitId = habitId) }
        Thread.sleep(2500)
        shot("${tag}_pin_dialog")
        val add = device.wait(Until.findObject(By.textContains("Add").clickable(true)), 4000)
            ?: device.findObject(By.textContains("ADICIONAR")) ?: device.findObject(By.textContains("Adicionar"))
        Log.i("HabitoTest", "[$tag] pin add button: ${add?.text}")
        add?.click()
        Thread.sleep(3000)
        shot("${tag}_after_add")
        device.pressHome()
        Thread.sleep(4000)
    }

    @Test fun singleHabitWidget() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Unico teste", emoji = "🎯", createdDay = Days.today() - 2, reminderEnabled = false))
        launchApp()
        pinAndConfirm(today = false, habitId = id, tag = "40")
        shot("41_home_single_widget")
        val title = device.wait(Until.findObject(By.text("Unico teste")), 8000)
        Log.i("HabitoTest", "single widget shows habit: ${title != null}")
        val circle = device.findObject(By.text("Marcar"))
        Log.i("HabitoTest", "single widget circle: ${circle != null}")
        circle?.click()
        Thread.sleep(5000)
        shot("42_single_after_tap")
        Log.i("HabitoTest", "single widget check: ${repo.dao.checkin(id, Days.today())}; shows ✓: ${device.findObject(By.text("✓ Feito")) != null}")
        assertNotNull("widget de um hábito não marcou", repo.dao.checkin(id, Days.today()))
    }

    @Test fun widgetUpdatesAfterAppCheckIn() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Sync teste", emoji = "🔄", createdDay = Days.today() - 2, reminderEnabled = false))
        launchApp()
        pinAndConfirm(today = true, tag = "50")
        launchApp()
        device.wait(Until.findObject(By.desc("Marcar Sync teste")), 5000)?.click()
        Thread.sleep(2000)
        device.pressBack()
        device.pressHome()
        Thread.sleep(5000)
        shot("51_widget_after_app_check")
        val synced = device.wait(Until.findObject(By.textContains("1/1")), 6000)
        Log.i("HabitoTest", "widget synced after app check: ${synced != null}; db=${repo.dao.checkin(id, Days.today())}")
        assertNotNull("widget não atualizou após marcar no app", synced)
    }

    @Test fun weekWidget() = runBlocking {
        val a = repo.saveHabit(Habit(name = "Semana A", emoji = "🅰️", createdDay = Days.today() - 6, reminderEnabled = false))
        val b = repo.saveHabit(Habit(name = "Semana B", emoji = "🅱️", createdDay = Days.today() - 6, reminderEnabled = false))
        repo.checkIn(a, false, Days.today() - 1)
        launchApp()
        InstrumentationRegistry.getInstrumentation().runOnMainSync { WidgetPin.requestWeek(ctx) }
        Thread.sleep(2500)
        device.wait(Until.findObject(By.textContains("Add").clickable(true)), 4000)?.click()
        Thread.sleep(3000)
        device.pressHome()
        Thread.sleep(4000)
        shot("60_week_widget")
        // toca no "•" de hoje da linha do hábito B
        val dots = device.findObjects(By.text("•"))
        Log.i("HabitoTest", "week widget today dots: ${dots.size}")
        dots.lastOrNull()?.click()
        Thread.sleep(5000)
        shot("61_week_after_tap")
        val marked = listOf(a, b).count { repo.dao.checkin(it, Days.today()) != null }
        Log.i("HabitoTest", "week widget marked today: $marked")
        assertTrue("widget semana não marcou", marked == 1)
    }

    @Test fun checkInTodayFromWidget() = runBlocking {
        val id = repo.saveHabit(Habit(name = "Widget teste", emoji = "🧪", createdDay = Days.today() - 2, reminderEnabled = false))
        launchApp()
        pinAndConfirm(today = true, tag = "20")
        shot("21_home_with_widget")
        val row = device.wait(Until.findObject(By.text("Widget teste")), 8000)
        Log.i("HabitoTest", "widget row found: ${row != null}")
        row?.click()
        Thread.sleep(5000)
        shot("22_after_widget_tap")
        val c = repo.dao.checkin(id, Days.today())
        Log.i("HabitoTest", "checkin today after widget tap: $c")
        assertNotNull("check-in de hoje pelo widget não foi salvo", c)
    }
}
