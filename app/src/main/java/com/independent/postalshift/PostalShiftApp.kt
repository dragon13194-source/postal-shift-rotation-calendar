package com.independent.postalshift

import android.app.Application
import com.independent.postalshift.data.local.PostalShiftDatabase
import com.independent.postalshift.data.preferences.UserPreferencesRepository

class PostalShiftApp : Application() {
    val database: PostalShiftDatabase by lazy { PostalShiftDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
}
