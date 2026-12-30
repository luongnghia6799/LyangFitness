package com.lyang.fitness

import android.app.Application
import com.lyang.fitness.data.db.FitnessDatabase
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.data.repository.FitnessRepository

class LyangFitnessApp : Application() {
    lateinit var catalogRepository: ExerciseCatalogRepository
        private set
    lateinit var fitnessRepository: FitnessRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = FitnessDatabase(this)
        catalogRepository = ExerciseCatalogRepository(this)
        fitnessRepository = FitnessRepository(database)
    }
}
