package io.flutter.plugins.videoplayer;

import android.content.Context;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.ResolvingDataSource;
import androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;

/** DASH with a caller-supplied Widevine license, independent of the MPD default. */
@UnstableApi
public final class WidevineVideoAsset extends VideoAsset {
  private final String license;
  private volatile Addresses current;

  private static final class Addresses {
    final String manifest;
    final String license;

    Addresses(String manifest, String license) {
      this.manifest = manifest;
      this.license = license;
    }
  }

  public WidevineVideoAsset(@NonNull String manifest, @NonNull String license) {
    super(manifest);
    this.license = license;
    current = new Addresses(manifest, license);
  }

  // A late refresh must not mutate the next media source on the same player.
  boolean renew(String expected, String manifest, String license) {
    if (!current.manifest.equals(expected)) return false;
    current = new Addresses(manifest, license);
    return true;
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

  // Segments and provisioning requests use their own addresses.
  DataSpec resolveMedia(DataSpec spec) {
    return spec.uri.toString().equals(assetUrl)
        ? spec.withUri(Uri.parse(current.manifest)) : spec;
  }

  DataSpec resolveLicense(DataSpec spec) {
    return spec.uri.toString().equals(license)
        ? spec.withUri(Uri.parse(current.license)) : spec;
  }

  @NonNull
  @Override
  public MediaSource.Factory getMediaSourceFactory(@NonNull Context context) {
    DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory();
    ResolvingDataSource.Factory media = new ResolvingDataSource.Factory(http, this::resolveMedia);
    DefaultDrmSessionManagerProvider drm = new DefaultDrmSessionManagerProvider();
    drm.setDrmHttpDataSourceFactory(new ResolvingDataSource.Factory(http, this::resolveLicense));
    return new DefaultMediaSourceFactory(media).setDrmSessionManagerProvider(drm);
  }
}
