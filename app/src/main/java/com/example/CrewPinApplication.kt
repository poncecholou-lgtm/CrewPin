package com.example

import android.app.Application
import com.example.data.repository.CrewPinRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

class CrewPinApplication : Application() {
    val firestore: FirebaseFirestore? by lazy {
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            runCatching {
                FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
            }.getOrNull()
        } else {
            null
        }
    }

    val repository: CrewPinRepository? by lazy {
        firestore?.let { CrewPinRepository(it) }
    }
}
