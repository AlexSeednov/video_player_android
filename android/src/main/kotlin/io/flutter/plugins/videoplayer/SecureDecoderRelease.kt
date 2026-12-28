package io.flutter.plugins.videoplayer

import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoTimeoutException
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime

/** Media3 delivers the decoder events on the application looper after release() returns. */
@UnstableApi
internal class SecureDecoderRelease : AnalyticsListener {
  private var activeDecoders = 0
  private var failure: FlutterError? = null
  private var completion: ((Result<Unit>) -> Unit)? = null

  override fun onVideoDecoderInitialized(
    eventTime: EventTime,
    decoderName: String,
    initializedTimestampMs: Long,
    initializationDurationMs: Long,
  ) {
    activeDecoders++
  }

  override fun onVideoDecoderReleased(eventTime: EventTime, decoderName: String) {
    if (activeDecoders > 0) activeDecoders--
  }

  override fun onPlayerError(eventTime: EventTime, error: PlaybackException) {
    val timeout = error.cause as? ExoTimeoutException ?: return
    if (timeout.timeoutOperation == ExoTimeoutException.TIMEOUT_OPERATION_RELEASE) {
      failure = FlutterError("VIDEO_RELEASE_TIMEOUT", "Media3 timed out releasing the player")
    }
  }

  override fun onPlayerReleased(eventTime: EventTime) {
    val reply = completion ?: return
    completion = null
    val error = failure ?: if (activeDecoders > 0) {
      FlutterError("VIDEO_RELEASE_DECODER_MISSING", "Missing decoder release confirmation")
    } else null
    reply(if (error == null) Result.success(Unit) else Result.failure(error))
  }

  companion object {
    @JvmStatic
    fun dispose(player: VideoPlayer, reply: (Result<Unit>) -> Unit) {
      val release = player.decoderRelease
      release?.completion = reply
      try {
        player.dispose()
        if (release == null) reply(Result.success(Unit))
      } catch (error: RuntimeException) {
        release?.completion = null
        reply(Result.failure(FlutterError("VIDEO_RELEASE_FAILED", error.javaClass.simpleName)))
      }
    }
  }
}
