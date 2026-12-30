package com.emm.drivetry

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

class DriveTryApp : Application() {

    lateinit var lab: Lab
        private set

    override fun onCreate() {
        super.onCreate()
        lab = Lab(this)
        lab.closeCutTries()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) = lab.cameBack()

                override fun onStop(owner: LifecycleOwner) = lab.left()
            },
        )
        copyEveryQuarterHour(this)
        watchBlockedNetwork(this, lab::networkBlocked)
    }
}
