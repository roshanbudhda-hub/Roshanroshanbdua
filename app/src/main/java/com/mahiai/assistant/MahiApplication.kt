package com.mahiai.assistant

import android.app.Application
import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import com.mahiai.assistant.commands.AndroidCommandController
import com.mahiai.assistant.data.ai.GeminiRepository
import com.mahiai.assistant.data.builder.ApkInstallerManager
import com.mahiai.assistant.data.builder.BuilderCloudClient
import com.mahiai.assistant.data.local.LocalStorageRepository
import com.mahiai.assistant.data.local.MahiDatabase
import com.mahiai.assistant.data.local.SettingsDataStore
import com.mahiai.assistant.data.network.NetworkConnectivityObserver
import com.mahiai.assistant.launcher.AppLauncherManager
import com.mahiai.assistant.voice.VoiceAssistantManager

class AppContainer(context: Context) {
    private val database = MahiDatabase.getInstance(context)
    val localStorage = LocalStorageRepository(database)
    val settingsDataStore = SettingsDataStore(context)
    val networkObserver = NetworkConnectivityObserver(context)
    val geminiRepository = GeminiRepository()
    val builderCloudClient = BuilderCloudClient()
    val apkInstallerManager = ApkInstallerManager(context)
    val voiceManager = VoiceAssistantManager(context)
    val appLauncherManager = AppLauncherManager(context)
    val androidCommandController = AndroidCommandController(context)
}

class MahiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) {
                DebugAppCheckProviderFactory.getInstance()
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            }
        )
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.networkObserver.unregister()
        container.voiceManager.destroy()
    }
}
