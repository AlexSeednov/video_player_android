package io.flutter.plugins.videoplayer;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;

/** DASH with a caller-supplied Widevine license, independent of the MPD default. */
@UnstableApi
public final class WidevineVideoAsset extends VideoAsset {
  private final String license;

  public WidevineVideoAsset(@NonNull String manifest, @NonNull String license) {
    super(manifest);
    this.license = license;
  }

  @Override
  public boolean requiresSecureSurface() {
    return true;
  }

  @NonNull
  @Override
  public MediaItem getMediaItem() {
    return new MediaItem.Builder()
        .setUri(assetUrl)
        .setMimeType(MimeTypes.APPLICATION_MPD)
        .setDrmConfiguration(new MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
            .setLicenseUri(license)
            .setForceDefaultLicenseUri(true)
            .build())
        .build();
  }

  @NonNull
  @Override
  public MediaSource.Factory getMediaSourceFactory(@NonNull Context context) {
    return new DefaultMediaSourceFactory(new DefaultHttpDataSource.Factory());
  }
}
