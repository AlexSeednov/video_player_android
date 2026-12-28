// Copyright 2013 The Flutter Authors
// Use of this source code is governed by a BSD-style license that can be
// found in the LICENSE file.

import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'messages.g.dart';

const String _videoViewType = 'plugins.flutter.dev/video_player_android';

/// Displays a platform view whose lifetime is managed by its caller.
///
/// Pass the same [controller] to a new surface widget to display the same
/// native view in a different location. Only display it in one place per frame.
class AndroidVideoPlayerSurface extends StatelessWidget {
  /// Displays an existing Android video surface.
  const AndroidVideoPlayerSurface({super.key, required this.controller});

  /// The native view to display.
  final AndroidViewController controller;

  /// Allocates a controller for the platform view of an existing video player.
  ///
  /// The caller creates and disposes the view. If no [viewId] is provided, a
  /// unique platform view ID is allocated automatically.
  static ExpensiveAndroidViewController createController({
    required int playerId,
    required TextDirection layoutDirection,
    int? viewId,
    VoidCallback? onFocus,
  }) {
    return PlatformViewsService.initExpensiveAndroidView(
      id: viewId ?? platformViewsRegistry.getNextPlatformViewId(),
      viewType: _videoViewType,
      layoutDirection: layoutDirection,
      creationParams: PlatformVideoViewCreationParams(playerId: playerId),
      creationParamsCodec: AndroidVideoPlayerApi.pigeonChannelCodec,
      onFocus: onFocus,
    );
  }

  @override
  Widget build(BuildContext context) {
    // Allow gesture detectors in Flutter controls above the video to receive taps.
    return IgnorePointer(
      child: AndroidViewSurface(
        controller: controller,
        gestureRecognizers: const <Factory<OneSequenceGestureRecognizer>>{},
        hitTestBehavior: PlatformViewHitTestBehavior.transparent,
      ),
    );
  }
}

/// A widget that displays a video player using a platform view.
class PlatformViewPlayer extends StatelessWidget {
  /// Creates a new instance of [PlatformViewPlayer].
  const PlatformViewPlayer({super.key, required this.playerId});

  /// The ID of the player.
  final int playerId;

  @override
  Widget build(BuildContext context) {
    return PlatformViewLink(
      key: ValueKey(playerId),
      viewType: _videoViewType,
      surfaceFactory: (_, controller) => AndroidVideoPlayerSurface(
        controller: controller as AndroidViewController,
      ),
      onCreatePlatformView: (PlatformViewCreationParams params) {
        return AndroidVideoPlayerSurface.createController(
            viewId: params.id,
            playerId: playerId,
            layoutDirection:
                Directionality.maybeOf(context) ?? TextDirection.ltr,
            onFocus: () => params.onFocusChanged(true),
          )
          ..addOnPlatformViewCreatedListener(params.onPlatformViewCreated)
          ..create();
      },
    );
  }
}
