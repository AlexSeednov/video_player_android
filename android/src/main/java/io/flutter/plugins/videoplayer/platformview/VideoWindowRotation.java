package io.flutter.plugins.videoplayer.platformview;

import android.app.Activity;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Keep the last submitted frame until Flutter lays out the video for the new window. */
final class VideoWindowRotation implements ViewTreeObserver.OnPreDrawListener {
  // A square or unchanged layout may never resize. Never hold the window for a decoder frame.
  private static final long MAX_WAIT_MS = 150;
  private final View video;
  @Nullable private View window;
  private int windowWidth;
  private int windowHeight;
  private int videoWidth;
  private int videoHeight;
  private long deadline;

  VideoWindowRotation(View video) {
    this.video = video;
  }

  void attach(@NonNull View view) {
    detach();
    window = view;
    view.getViewTreeObserver().addOnPreDrawListener(this);
  }

  void detach() {
    if (window == null) return;
    ViewTreeObserver observer = window.getViewTreeObserver();
    if (observer.isAlive()) observer.removeOnPreDrawListener(this);
    window = null;
    windowWidth = windowHeight = 0;
    deadline = 0;
  }

  @Override
  public boolean onPreDraw() {
    View view = window;
    if (view == null) return true;
    int width = view.getWidth();
    int height = view.getHeight();
    boolean rotated = windowWidth > 0 && windowHeight > 0
        && (windowWidth > windowHeight) != (width > height);
    windowWidth = width;
    windowHeight = height;
    if (rotated && Build.VERSION.SDK_INT >= 26 && view.getContext() instanceof Activity
        && !((Activity) view.getContext()).isInPictureInPictureMode()) {
      deadline = SystemClock.uptimeMillis() + MAX_WAIT_MS;
    }
    if (deadline != 0 && videoWidth == video.getWidth() && videoHeight == video.getHeight()
        && video.isShown() && SystemClock.uptimeMillis() < deadline) {
      view.postInvalidateOnAnimation();
      return false;
    }
    deadline = 0;
    videoWidth = video.getWidth();
    videoHeight = video.getHeight();
    return true;
  }
}
