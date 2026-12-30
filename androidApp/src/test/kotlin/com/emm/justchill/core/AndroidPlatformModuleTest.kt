package com.emm.justchill.core

import com.emm.justchill.core.platform.DeviceTimeSource
import org.junit.Test
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import kotlin.test.assertSame
import kotlin.time.TimeSource

class AndroidPlatformModuleTest {

    @Test
    fun `androidPlatformModule times a notice with the clock that runs while the phone sleeps`() {
        val koin: Koin = koinApplication { modules(androidPlatformModule) }.koin

        try {
            assertSame(DeviceTimeSource, koin.get<TimeSource>())
        } finally {
            koin.close()
        }
    }
}
