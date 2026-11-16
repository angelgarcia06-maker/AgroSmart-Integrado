package com.agrosmart.field

import android.app.Application
import com.agrosmart.field.data.repository.AgroSmartRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AgroSmartApp : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    lateinit var repository: AgroSmartRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AgroSmartRepository.getInstance(this, applicationScope)
    }
}

