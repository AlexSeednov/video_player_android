// Copyright 2013 The Flutter Authors
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package io.flutter.plugins.videoplayer;

import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.LoadControl;
import java.util.concurrent.TimeUnit;

public class VideoPlayerOptions {
  public boolean mixWithOthers;
  public long startPositionMs;

  // Written on the application thread, read on ExoPlayer's playback thread.
  private volatile long initialBufferUs;

  void setInitialBufferMs(Long durationMs) {
    initialBufferUs = durationMs == null ? 0 : TimeUnit.MILLISECONDS.toMicros(durationMs);
  }

  boolean reachedInitialBuffer(long bufferedUs) {
    long limit = initialBufferUs;
    return limit > 0 && bufferedUs >= limit;
  }

  @UnstableApi
  public LoadControl createLoadControl() {
    return new DefaultLoadControl() {
      @Override
      public boolean shouldContinueLoading(Parameters parameters) {
        return !reachedInitialBuffer(parameters.bufferedDurationUs)
            && super.shouldContinueLoading(parameters);
      }
    };
  }

  VideoPlayerOptions forSource(CreationOptions source) {
    VideoPlayerOptions result = new VideoPlayerOptions();
    result.mixWithOthers = mixWithOthers;
    result.setInitialBufferMs(source.getInitialBufferMs());
    Long position = source.getStartPositionMs();
    result.startPositionMs = position == null ? 0 : Math.max(0, position);
    return result;
  }
}
