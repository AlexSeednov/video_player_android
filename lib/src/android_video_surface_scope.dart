import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import 'platform_view_player.dart';

/// The native ID belongs to one controller for its whole lifetime.
abstract interface class AndroidSurfacePlayer {
  ///
  int get playerId;
}

/// Место вывода видео, запрошенное экраном плеера или PiP.
typedef _VideoTarget<T extends AndroidSurfacePlayer> = ({
  T player,
  TextDirection direction,
  bool pictureInPicture,
  bool systemPictureInPicture,
});

/// Единственное место, где Android-видеослой рисуется в текущем кадре.
typedef AndroidVideoSurfacePlacement<T extends AndroidSurfacePlayer> = ({
  Object target,
  T player,
  AndroidViewController surface,
});

/// Владеет нативным представлением независимо от экрана, который рисует видео.
final class AndroidVideoSurfaceScope<T extends AndroidSurfacePlayer>
    extends StatefulWidget {
  ///
  const AndroidVideoSurfaceScope({
    required this.playback,
    required this.onSurfaceError,
    required this.child,
    this.onLog,
    this.onDisposeError,
    super.key,
  });

  ///
  final ValueListenable<T?> playback;

  /// Передаёт ошибку создания актуального видеослоя в механизм восстановления.
  final void Function({
    required T controller,
    required Object error,
    required StackTrace stack,
  })
  onSurfaceError;

  ///
  final Widget child;

  ///
  final ValueChanged<String>? onLog;

  ///
  final void Function(Object error, StackTrace stack)? onDisposeError;

  ///
  static AndroidVideoSurfaceOwner<P>? maybeOf<P extends AndroidSurfacePlayer>(
    BuildContext context,
  ) => context.dependOnInheritedWidgetOfExactType<_SurfaceScope<P>>()?.owner;

  ///
  @override
  State<AndroidVideoSurfaceScope<T>> createState() =>
      AndroidVideoSurfaceOwner<T>();
}

/// Переиспользует один platform view, пока он нужен текущему плееру.
final class AndroidVideoSurfaceOwner<T extends AndroidSurfacePlayer>
    extends State<AndroidVideoSurfaceScope<T>> {
  final _targets = <Object, _VideoTarget<T>>{};

  ///
  final _placement = ValueNotifier<AndroidVideoSurfacePlacement<T>?>(null);

  ///
  ValueListenable<AndroidVideoSurfacePlacement<T>?> get placement => _placement;

  ///
  AndroidViewController? _surface;

  ///
  T? _surfacePlayer;

  ///
  Future<void>? _creating;

  ///
  bool _updateScheduled = false;

  /// После закрытия системного PiP Android может повторно показать
  /// представление со старой геометрией, даже если Flutter его уже скрыл.
  bool _wasInSystemPictureInPicture = false;

  ///
  @override
  void initState() {
    super.initState();
    widget.playback.addListener(_scheduleUpdate);
  }

  ///
  @override
  void didUpdateWidget(AndroidVideoSurfaceScope<T> oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.playback == widget.playback) return;
    oldWidget.playback.removeListener(_scheduleUpdate);
    widget.playback.addListener(_scheduleUpdate);
    _scheduleUpdate();
  }

  ///
  void show(
    Object target, {
    required T player,
    required TextDirection direction,
    required bool pictureInPicture,
    required bool systemPictureInPicture,
  }) {
    _targets[target] = (
      player: player,
      direction: direction,
      pictureInPicture: pictureInPicture,
      systemPictureInPicture: systemPictureInPicture,
    );
    _scheduleUpdate();
  }

  ///
  void hide(Object target) {
    if (_targets.remove(target) != null) _scheduleUpdate();
  }

  /// Навигация и PiP могут заменить несколько виджетов в одном кадре.
  void _scheduleUpdate() {
    if (!mounted || _updateScheduled) return;
    _updateScheduled = true;
    WidgetsBinding.instance
      ..addPostFrameCallback((_) {
        _updateScheduled = false;
        if (mounted) _updateSurface();
      })
      ..ensureVisualUpdate();
  }

  ///
  void _updateSurface() {
    final player = widget.playback.value;
    final candidates = _targets.entries.where(
      (entry) => identical(entry.value.player, player),
    );
    final target =
        candidates.where((entry) => entry.value.pictureInPicture).lastOrNull ??
        candidates.lastOrNull;
    final closedSystemWindow = target == null && _wasInSystemPictureInPicture;
    _wasInSystemPictureInPicture =
        target?.value.systemPictureInPicture ?? false;
    if (_surfacePlayer != null &&
        (closedSystemWindow || !identical(_surfacePlayer, player))) {
      _placement.value = null;
      final surface = _surface!;
      final creating = _creating!;
      _surface = null;
      _surfacePlayer = null;
      _creating = null;

      // AndroidViewSurface сначала должен убрать слушатель контроллера.
      WidgetsBinding.instance
        ..addPostFrameCallback((_) {
          unawaited(_disposeSurface(surface, creating));
        })
        ..ensureVisualUpdate();
    }

    if (target == null || player == null || player.playerId < 0) {
      _placement.value = null;
      return;
    }

    final surface = _surface ?? _createSurface(player, target.value.direction);
    if (surface.isCreated) {
      _placement.value = (target: target.key, player: player, surface: surface);
    }
  }

  ///
  AndroidViewController _createSurface(T player, TextDirection direction) {
    final surface = AndroidVideoPlayerSurface.createController(
      playerId: player.playerId,
      layoutDirection: direction,
    );
    _surface = surface;
    _surfacePlayer = player;
    _creating = _initializeSurface(surface, player);
    return surface;
  }

  ///
  Future<void> _initializeSurface(
    AndroidViewController surface,
    T player,
  ) async {
    try {
      await surface.create();
      widget.onLog?.call(
        'Created view ${surface.viewId} for player ${player.playerId}',
      );
      if (identical(_surface, surface)) _scheduleUpdate();
    } catch (error, stackTrace) {
      if (mounted &&
          identical(_surface, surface) &&
          identical(widget.playback.value, player)) {
        widget.onSurfaceError(
          controller: player,
          error: error,
          stack: stackTrace,
        );
      }
    }
  }

  ///
  Future<void> _disposeSurface(
    AndroidViewController surface,
    Future<void> creating,
  ) async {
    await creating;
    try {
      await surface.dispose();
      widget.onLog?.call('Disposed view ${surface.viewId}');
    } catch (error, stackTrace) {
      widget.onDisposeError?.call(error, stackTrace);
    }
  }

  ///
  @override
  void dispose() {
    widget.playback.removeListener(_scheduleUpdate);
    final surface = _surface;
    if (surface != null) unawaited(_disposeSurface(surface, _creating!));
    _placement.dispose();
    super.dispose();
  }

  ///
  @override
  Widget build(BuildContext context) =>
      _SurfaceScope<T>(owner: this, child: widget.child);
}

///
final class _SurfaceScope<T extends AndroidSurfacePlayer>
    extends InheritedWidget {
  ///
  const _SurfaceScope({required this.owner, required super.child});

  ///
  final AndroidVideoSurfaceOwner<T> owner;

  ///
  @override
  bool updateShouldNotify(_SurfaceScope<T> oldWidget) =>
      owner != oldWidget.owner;
}
