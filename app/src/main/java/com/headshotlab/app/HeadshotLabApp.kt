package com.headshotlab.app

import android.app.Application
import com.headshotlab.app.data.local.AppPreferences
import com.headshotlab.app.data.local.HeadshotLabDatabase
import com.headshotlab.app.data.local.HeadshotLabRepository

/**
 * كلاس التطبيق الرئيسي لتهيئة قاعدة البيانات والتفضيلات المحلية بدون أي مكتبات خارجية.
 */
class HeadshotLabApp : Application() {
    lateinit var repository: HeadshotLabRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = HeadshotLabDatabase.getInstance(this)
        val preferences = AppPreferences(this)
        repository = HeadshotLabRepository(database, preferences)
    }
}
