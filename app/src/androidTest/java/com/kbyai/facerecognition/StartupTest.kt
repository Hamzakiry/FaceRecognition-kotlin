package com.kbyai.facerecognition

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StartupTest {
    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "captures")
        folder.mkdirs()
        File(folder, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    @Test fun mainAndSettingsOpenEvenWhenNativeSdkIsUnavailable() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue(activity.findViewById<Button>(R.id.buttonSettings).isEnabled)
                if (!SdkState.ready) {
                    assertFalse(activity.findViewById<Button>(R.id.buttonEnroll).isEnabled)
                    assertFalse(activity.findViewById<Button>(R.id.buttonIdentify).isEnabled)
                    assertTrue(activity.findViewById<TextView>(R.id.textWarning).text.isNotBlank())
                }
            }
            capture("home.png")
        }
        ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { assertFalse(it.isFinishing) }
            capture("settings.png")
        }
    }
}
