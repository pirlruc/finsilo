package com.pirlruc.finsilo.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.pirlruc.finsilo.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class UiTextTest {
    @Test
    fun absentResourcesUseTheEnglishFallback() {
        val text = UiText()
        assertEquals("Portfolio", text.get(R.string.metric_portfolio, "Portfolio"))
        assertEquals(
            "Too many attempts. Try again in 3 second(s).",
            text.get(R.string.lock_too_many, "Too many attempts. Try again in %1\$d second(s).", 3),
        )
    }

    @Test
    fun resourcesReplaceTheFallback() {
        val resources = ApplicationProvider.getApplicationContext<Application>().resources
        val text = UiText(resources)
        assertEquals("Portfolio", text.get(R.string.metric_portfolio, "unused"))
        assertEquals(
            "Too many attempts. Try again in 3 second(s).",
            text.get(R.string.lock_too_many, "unused", 3),
        )
    }
}
