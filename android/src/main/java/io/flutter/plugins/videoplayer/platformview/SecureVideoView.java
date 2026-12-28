package io.flutter.plugins.videoplayer.platformview;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.VideoSize;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import io.flutter.plugin.platform.PlatformView;

/** The decoder always renders to the secure SurfaceView itself. */
@OptIn(markerClass = UnstableApi.class)
final class SecureVideoView implements PlatformView, Player.Listener, SurfaceHolder.Callback {
  interface Owner {
    boolean isAttached();
  }

  private final FrameLayout container;
  private final VideoWindowRotation rotation;
  private final ColorDrawable shutter = new ColorDrawable(Color.BLACK);
  private final SurfaceView surface;
  private final ExoPlayer player;
  private final Owner owner;
  private boolean surfaceCreated;

  SecureVideoView(Context context, ExoPlayer player, Owner owner) {
    this.owner = owner;
    this.player = player;
    container = new FrameLayout(context);
    rotation = new VideoWindowRotation(container);
    // Show black only until Media3 renders a new source or restores a lost surface.
    container.setForeground(shutter);
    surface = new SurfaceView(context);
    surface.setSecure(true);
    if (Build.VERSION.SDK_INT >= 34) {
      surface.setSurfaceLifecycle(SurfaceView.SURFACE_LIFECYCLE_FOLLOWS_ATTACHMENT);
    }
    container.addView(surface, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    surface.getHolder().addCallback(this);
    player.addListener(this);
    onVideoSizeChanged(player.getVideoSize());
    player.setVideoSurfaceView(surface);
  }

  @Override
  public void onVideoSizeChanged(@NonNull VideoSize size) {
    // SurfaceFlinger scales the buffer with the view. Rotation never resizes the decoder target.
    if (size.width > 0 && size.height > 0) {
      surface.getHolder().setFixedSize(size.width, size.height);
    }
  }

  @Override
  public void onMediaItemTransition(@Nullable MediaItem item, int reason) {
    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
      container.setForeground(shutter);
    }
  }

  @Override
  public void onRenderedFirstFrame() {
    if (surfaceCreated) container.setForeground(null);
  }

  @Override
  public void surfaceCreated(@NonNull SurfaceHolder holder) {
    surfaceCreated = true;
  }

  @Override
  public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {}

  @Override
  public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
    surfaceCreated = false;
    container.setForeground(shutter);
  }

  @NonNull
  @Override
  public View getView() {
    return container;
  }

  @Override
  public void onFlutterViewAttached(@NonNull View flutterView) {
    rotation.attach(flutterView);
  }

  @Override
  public void onFlutterViewDetached() {
    rotation.detach();
  }

  @Override
  public void dispose() {
    rotation.detach();
    surface.getHolder().removeCallback(this);
    player.removeListener(this);
    // A newer PiP view may already own a different surface.
    if (owner.isAttached()) player.clearVideoSurfaceView(surface);
  }
}
