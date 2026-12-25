package com.emm.justchill.core.platform

import android.app.Activity
import io.mockk.mockk
import org.junit.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class CurrentActivityHolderTest {

    private val holder = CurrentActivityHolder()

    @Test
    fun `an old activity pausing late never clears the one that already resumed`() {
        val old: Activity = mockk()
        val resumed: Activity = mockk()

        holder.onActivityResumed(old)
        holder.onActivityResumed(resumed)
        holder.onActivityPaused(old)

        assertSame(resumed, holder.current)
    }

    @Test
    fun `the held activity is gone once it pauses`() {
        val activity: Activity = mockk()

        holder.onActivityResumed(activity)
        holder.onActivityPaused(activity)

        assertNull(holder.current)
    }
}
