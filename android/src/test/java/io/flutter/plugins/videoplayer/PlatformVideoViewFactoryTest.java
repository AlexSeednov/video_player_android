// Copyright 2013 The Flutter Authors
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

package io.flutter.plugins.videoplayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.*;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.test.core.app.ApplicationProvider;
import io.flutter.plugin.platform.PlatformView;
import io.flutter.plugins.videoplayer.platformview.PlatformVideoView;
import io.flutter.plugins.videoplayer.platformview.PlatformVideoViewFactory;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class PlatformVideoViewFactoryTest {
  @Test
  public void secureViewCoversTheSurfaceUntilTheFirstFrame() {
    final Context context = ApplicationProvider.getApplicationContext();
    final VideoPlayer videoPlayer = mock(VideoPlayer.class);
    final ExoPlayer player = mock(ExoPlayer.class);
    when(videoPlayer.getExoPlayer()).thenReturn(player);
    when(player.getVideoSize()).thenReturn(new androidx.media3.common.VideoSize(1280, 720));
    when(videoPlayer.requiresSecureSurface()).thenReturn(true);
    final PlatformVideoViewFactory factory = new PlatformVideoViewFactory(id -> videoPlayer);
    final PlatformView view = factory.create(context, 0, new PlatformVideoViewCreationParams(1L));
    final FrameLayout container = (FrameLayout) view.getView();
    final SurfaceView surface = (SurfaceView) container.getChildAt(0);
    final ArgumentCaptor<Player.Listener> listener = ArgumentCaptor.forClass(Player.Listener.class);
    verify(player).addListener(listener.capture());
    verify(player).setVideoSurfaceView(surface);
    final SurfaceHolder.Callback lifecycle = (SurfaceHolder.Callback) view;
    listener.getValue().onRenderedFirstFrame();
    assertEquals(Color.BLACK, ((ColorDrawable) container.getForeground()).getColor());
    lifecycle.surfaceCreated(surface.getHolder());
    listener.getValue().onRenderedFirstFrame();
    assertNull(container.getForeground());
    lifecycle.surfaceDestroyed(surface.getHolder());
    listener.getValue().onRenderedFirstFrame();
    assertEquals(Color.BLACK, ((ColorDrawable) container.getForeground()).getColor());
    lifecycle.surfaceCreated(surface.getHolder());
    listener.getValue().onRenderedFirstFrame();
    assertNull(container.getForeground());
    view.dispose();
    verify(player).removeListener(listener.getValue());
    verify(player).clearVideoSurfaceView(surface);
  }

  @Test
  public void createsPlatformVideoViewBasedOnSuppliedArguments() {
    final PlatformVideoViewFactory.VideoPlayerProvider videoPlayerProvider =
        mock(PlatformVideoViewFactory.VideoPlayerProvider.class);
    final VideoPlayer videoPlayer = mock(VideoPlayer.class);
    final Context context = ApplicationProvider.getApplicationContext();
    final ExoPlayer exoPlayer = new ExoPlayer.Builder(context).build();
    final long playerId = 1L;

    when(videoPlayerProvider.getVideoPlayer(playerId)).thenReturn(videoPlayer);
    when(videoPlayer.getExoPlayer()).thenReturn(exoPlayer);

    final PlatformVideoViewFactory factory = new PlatformVideoViewFactory(videoPlayerProvider);
    final PlatformVideoViewCreationParams args = new PlatformVideoViewCreationParams(playerId);

    final PlatformView view = factory.create(context, 0, args);

    assertTrue(view instanceof PlatformVideoView);
    verify(videoPlayerProvider).getVideoPlayer(playerId);
    verify(videoPlayer).getExoPlayer();

    exoPlayer.release();
  }
}
