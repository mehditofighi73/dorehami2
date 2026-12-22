package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun appNameIsPatogh2() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("پاتوق ۲", context.getString(R.string.app_name))
  }

  @Test
  fun applicationIdRemainsStableForFirebaseRegistration() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("com.aistudio.patoogh.kzxqmp", context.packageName)
  }
}
