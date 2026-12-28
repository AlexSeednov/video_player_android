package io.flutter.plugins.videoplayer

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoTimeoutException
import androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

@UnstableApi
class SecureDecoderReleaseTest {
  private val player = mock(VideoPlayer::class.java)
  private val time = mock(EventTime::class.java)
  private val release = SecureDecoderRelease()
  private var result: Result<Unit>? = null

  private fun startRelease() {
    player.decoderRelease = release
    release.onVideoDecoderInitialized(time, "secure", 0, 0)
    SecureDecoderRelease.dispose(player) { result = it }
    verify(player).dispose()
    assertNull(result)
  }

  @Test
  fun waitsForDecoderAndPlayerRelease() {
    startRelease()
    release.onVideoDecoderReleased(time, "secure")
    assertNull(result)
    release.onPlayerReleased(time)
    assertTrue(result!!.isSuccess)
  }

  @Test
  fun missingDecoderReleaseIsAnError() {
    startRelease()
    release.onPlayerReleased(time)
    assertEquals("VIDEO_RELEASE_DECODER_MISSING", (result!!.exceptionOrNull() as FlutterError).code)
  }

  @Test
  fun timeoutIsNotAConfirmation() {
    startRelease()
    val timeout = ExoTimeoutException(ExoTimeoutException.TIMEOUT_OPERATION_RELEASE)
    release.onPlayerError(time, ExoPlaybackException.createForUnexpected(timeout))
    release.onVideoDecoderReleased(time, "secure")
    release.onPlayerReleased(time)
    assertEquals("VIDEO_RELEASE_TIMEOUT", (result!!.exceptionOrNull() as FlutterError).code)
  }
}
