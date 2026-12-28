# video\_player\_android

The Android implementation of [`video_player`][1].

## Usage

This package is [endorsed][2], which means you can simply use `video_player`
normally. This package will be automatically included in your app when you do,
so you do not need to add it to your `pubspec.yaml`.

However, if you `import` this package to use any of its APIs directly, you
should add it to your `pubspec.yaml` as usual.

## Protected video

Set `AndroidVideoSource.initialBufferMs` to stop loading once ExoPlayer has
enough media ahead of the start position. The first play request restores
the default loading policy for that source, including subsequent pauses.
A complete segment can exceed the target.

Use `AndroidVideoSource` with a separate license URI for Widevine DASH.
Register a cache provider with `setWidevineProvider` for offline IDs and return
`VideoAsset.offlineWidevine` with the package's media source factory.
Pass `startPositionMs` when available so Media3 opens at the intended segment.
Use one `AndroidVideoSurfaceScope` per playback owner and register presentation
targets with `show` and `hide`. Forward surface creation failures to the caller.

Before entering picture-in-picture, call `getSingleVisibleVideoBounds(window.decorView)`
on the engine's `VideoPlayerPlugin`. Pass the result to `setSourceRectHint` if
present. The plugin holds the output weakly and returns no bounds if the window
has zero or multiple visible platform videos.

For other asset types, register a per-engine asset resolver with `VideoPlayerPlugin.setAssetResolver`.
Return a `WidevineVideoAsset` for DASH with a license URL or a custom
`VideoAsset` for offline playback. Override `requiresSecureSurface()` for
protected assets and use `VideoViewType.platformView`. Returning null delegates
ordinary sources to the standard resolver.

## Known issues

Using `VideoViewType.platformView` is not currently recommended on Android due to a known [issue][3] affecting platform views on Android.

[1]: https://pub.dev/packages/video_player
[2]: https://flutter.dev/to/endorsed-federated-plugin
[3]: https://github.com/flutter/flutter/issues/164899
