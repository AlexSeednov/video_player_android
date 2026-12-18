package io.flutter.plugins.videoplayer.platformview;

import android.content.Context;
import android.view.SurfaceView;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import io.flutter.plugin.platform.PlatformView;

/** A secure surface stays in the window hierarchy, including during PiP. */
@OptIn(markerClass = UnstableApi.class)
final class SecureVideoView implements PlatformView {
  interface Owner {
    boolean isAttached();
  }

  private final SurfaceView surface;
  private final ExoPlayer player;
  private final Owner owner;

  SecureVideoView(Context context, ExoPlayer player, Owner owner) {
    this.owner = owner;
    this.player = player;
    surface = new SurfaceView(context);
    surface.setSecure(true);
    player.setVideoSurfaceView(surface);
  }

  @NonNull
  @Override
  public View getView() {
    return surface;
  }

  @Override
  public void dispose() {
    // A newer PiP view may already own a different surface.
    if (owner.isAttached()) player.clearVideoSurfaceView(surface);
  }
}
