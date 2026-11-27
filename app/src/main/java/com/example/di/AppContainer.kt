package com.example.di

import android.content.Context
import com.example.data.TodoRepository
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.MoodleApiClient
import com.example.domain.TaskSyncEngine
import com.example.widget.WidgetUpdater

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val moodleApiClient: MoodleApiClient by lazy { MoodleApiClient() }

    val syncEngine: TaskSyncEngine by lazy {
        TaskSyncEngine(
            todoDao = database.todoDao(),
            materialDao = database.courseMaterialDao(),
            prefs = preferencesRepository,
            moodleClient = moodleApiClient,
            portalDao = database.moodleCoursePortalDao()
        )
    }

    val todoRepository: TodoRepository by lazy {
        TodoRepository(
            todoDao = database.todoDao(),
            materialDao = database.courseMaterialDao(),
            prefs = preferencesRepository,
            syncEngine = syncEngine,
            portalDao = database.moodleCoursePortalDao(),
            onDataChanged = { WidgetUpdater.refreshAll(appContext) }
        )
    }
}
