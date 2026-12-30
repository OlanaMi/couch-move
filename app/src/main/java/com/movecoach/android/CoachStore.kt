package com.movecoach.android

import android.content.Context
import com.movecoach.core.CoachConfig
import com.movecoach.core.DailyCoverageLog

class CoachStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): CoachConfig = CoachConfig.parse(prefs.getString(KEY_CONFIG, null))

    fun saveConfig(config: CoachConfig) {
        prefs.edit().putString(KEY_CONFIG, config.serialize()).apply()
    }

    fun loadLog(): DailyCoverageLog = DailyCoverageLog.parse(prefs.getString(KEY_COVERAGE_LOG, null))

    fun saveLog(log: DailyCoverageLog) {
        prefs.edit().putString(KEY_COVERAGE_LOG, log.serialize()).apply()
    }

    companion object {
        const val PREFS_NAME = "move_coach_prefs"
        private const val KEY_CONFIG = "config"
        private const val KEY_COVERAGE_LOG = "coverage_log"
    }
}
