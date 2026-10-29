package org.example

import android.app.Application
import org.example.core.ServiceLocator

/** Точка входа приложения: инициализация зависимостей и локальной БД при старте. */
class MobileApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
