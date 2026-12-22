package com.dlox.monograph

import android.app.Application
import com.dlox.monograph.data.MonographStore

class MonographApplication : Application() {
    val store: MonographStore by lazy { MonographStore(this) }
}
