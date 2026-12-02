package com.pirlruc.finsilo.data.remote

import android.content.SharedPreferences
import com.pirlruc.finsilo.data.security.commitObserved
import java.time.LocalDate

/** Free-tier Alpha Vantage cap shared by quotes and statement calls. */
class AlphaVantageCallBudget(
    private val limit: Int = DAILY_LIMIT,
    private val prefs: SharedPreferences? = null,
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    private var day: LocalDate = today()
    private var used: Int = 0

    fun take(): Boolean = synchronized(this) {
        val now = today()
        val storedDay = prefs?.getString(DAY, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (prefs != null && storedDay == now) used = prefs.getInt(USED, 0)
        if (now != day && prefs == null) {
            day = now
            used = 0
        }
        if (prefs != null && storedDay != now) used = 0
        if (used >= limit) return false
        used += 1
        day = now
        prefs?.edit()?.putString(DAY, now.toString())?.putInt(USED, used)?.commitObserved()
        true
    }

    companion object {
        const val DAILY_LIMIT: Int = 25
        private const val DAY = "day"
        private const val USED = "used"
    }
}
