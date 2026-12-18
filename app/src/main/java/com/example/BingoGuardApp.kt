package com.example

import android.app.Application
import com.example.core.FeedbackController
import com.example.data.BingoDatabase
import com.example.data.BingoRepository
import com.example.data.LocalPreferences
import com.example.network.AdminHttpServer
import com.example.network.RegistrarApiClient

class AppContainer(application: Application) {
  val database: BingoDatabase by lazy { BingoDatabase.getInstance(application) }
  val preferences: LocalPreferences by lazy { LocalPreferences(application) }
  val repository: BingoRepository by lazy {
    BingoRepository(
      context = application,
      dao = database.registeredCardDao(),
      preferences = preferences,
    )
  }
  val adminHttpServer: AdminHttpServer by lazy { AdminHttpServer(repository) }
  val registrarApiClient: RegistrarApiClient by lazy { RegistrarApiClient() }
  val feedbackController: FeedbackController by lazy { FeedbackController(application) }
}

class BingoGuardApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
