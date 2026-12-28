package io.flutter.plugins.videoplayer.platformview;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.graphics.Rect;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public final class PlatformViewBoundsTest {
  @Test
  public void useOnlyTheCurrentAttachedOutput() {
    PlatformViewVideoPlayer player = mock(PlatformViewVideoPlayer.class, CALLS_REAL_METHODS);
    View root = mock(View.class);
    View surface = mock(View.class);
    when(surface.getRootView()).thenReturn(root);
    when(surface.isShown()).thenReturn(true);
    when(surface.isAttachedToWindow()).thenReturn(true);
    when(surface.getGlobalVisibleRect(any(Rect.class))).thenAnswer(call -> {
      Rect rect = call.getArgument(0);
      rect.set(4, 22, 644, 382);
      return true;
    });

    player.setOutput(surface);
    assertEquals(new Rect(4, 22, 644, 382), player.getVisibleBounds(root));
    assertNull(player.getVisibleBounds(mock(View.class)));
    when(surface.isShown()).thenReturn(false);
    assertNull(player.getVisibleBounds(root));
    when(surface.isShown()).thenReturn(true);
    when(surface.isAttachedToWindow()).thenReturn(false);
    assertNull(player.getVisibleBounds(root));
    when(surface.isAttachedToWindow()).thenReturn(true);
    player.setOutput(mock(View.class));
    assertNull(player.getVisibleBounds(root));
  }
}
