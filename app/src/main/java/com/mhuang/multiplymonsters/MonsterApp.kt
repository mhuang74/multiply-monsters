package com.mhuang.multiplymonsters

import android.app.Application
import com.mhuang.multiplymonsters.audio.SoundEffects
import com.mhuang.multiplymonsters.data.AppDatabase
import com.mhuang.multiplymonsters.data.ProgressRepository
import com.mhuang.multiplymonsters.data.SettingsStore

class MonsterApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.build(this) }
    val repository: ProgressRepository by lazy { ProgressRepository(database) }
    val settings: SettingsStore by lazy { SettingsStore(this) }
    val sound: SoundEffects by lazy {
        SoundEffects().also { it.enabled = settings.soundOn }
    }
}
