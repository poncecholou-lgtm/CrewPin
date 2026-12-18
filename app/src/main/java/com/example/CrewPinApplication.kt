package com.example

import android.app.Application
import com.example.data.repository.CrewPinRepository
import com.google.firebase.firestore.FirebaseFirestore

class CrewPinApplication : Application() {
    lateinit var firestore: FirebaseFirestore
        private set

    lateinit var repository: CrewPinRepository
        private set

    override fun onCreate() {
        super.onCreate()
        firestore = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        repository = CrewPinRepository(firestore)
    }
}
