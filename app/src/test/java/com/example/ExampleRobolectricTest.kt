package com.example

import android.app.Application
import android.content.Context
import com.example.core.CustomCardPack
import com.example.core.QrCodeHelper
import com.example.data.HaftSangCard
import com.example.data.LocationItem
import com.example.data.TaarofScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }
  @Test
  fun `creating groups respects the maximum and keeps the active group valid`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("patoogh_local_storage", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()

    val viewModel = PatooghViewModel(app)
    viewModel.sound.soundEnabled = false
    viewModel.sound.vibrationEnabled = false

    repeat(19) { viewModel.createGroup("جمع تازه") }
    val beforeLimit = viewModel.uiState.value
    assertEquals(20, beforeLimit.groups.size)

    viewModel.createGroup("جمع اضافه")
    val afterLimit = viewModel.uiState.value
    assertEquals(20, afterLimit.groups.size)
    assertEquals(beforeLimit.activeGroupId, afterLimit.activeGroupId)
    assertNotNull(afterLimit.groups.firstOrNull { it.id == afterLimit.activeGroupId })
    assertEquals(afterLimit.groups.first { it.id == afterLimit.activeGroupId }.players, afterLimit.players)
  }

  @Test
  fun `custom card pack QR payload round trips`() {
    val original = CustomCardPack(
      shahnamehPrompts = listOf("خاطره‌ی کودکی"),
      proverbs = listOf("از این ستون به آن ستون فرج است"),
      haftSangCards = listOf(HaftSangCard("یک عبارت", "موقعیت", 2, listOf("ممنوع"))),
      taarofCards = listOf(TaarofScenario("تعارف", "سناریو", "شروع")),
      locations = listOf(LocationItem("رشت", listOf("باران", "شمال"))),
    )
    val decoded = QrCodeHelper.decodePackFromCode(QrCodeHelper.encodePackToCode(original))
    assertEquals(original, decoded)
  }

  @Test
  fun `oversized custom pack QR payload is rejected before decoding`() {
    assertNull(QrCodeHelper.decodePackFromCode("PATOOGH1:" + "A".repeat(100_001)))
  }
}
