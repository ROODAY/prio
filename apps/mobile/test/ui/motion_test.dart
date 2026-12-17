import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:velvet/src/rust/api/types.dart';
import 'package:velvet/src/ui/home/flip.dart';

import '../support/fake_engine.dart';
import '../support/pump_app.dart';

const _frame = Duration(milliseconds: 16);
const _mine = ListKeyDto.myTasks();
final _errands = summary('Errands', open: 1);

ListSummaryDto _summary([SortModeDto sort = SortModeDto.myOrder]) =>
    ListSummaryDto(key: _mine, name: 'My Tasks', sort: sort, openCount: 3);

/// My Tasks with one row per title (id = title), and an Errands list.
FakeEngineApi _engine(List<String> titles) {
  final engine = FakeEngineApi()..listsResult = [_summary(), _errands];
  _show(engine, titles);
  engine.views[_errands.key] = view(_errands);
  for (final t in titles) {
    engine.tasks[t] = item(t);
  }
  return engine;
}

/// Scripts My Tasks to show [titles] from the next refresh on.
void _show(FakeEngineApi engine, List<String> titles) => engine.views[_mine] =
    view(_summary(), open: [for (final t in titles) node(item(t))]);

/// [text]'s row in the list (not the lifted copy of a drag).
double _top(WidgetTester tester, String text) => tester
    .getTopLeft(
      find.descendant(of: find.byType(FlipBox), matching: find.text(text)),
    )
    .dy;

/// [text]'s top now, then after each of [frames] 16 ms frames.
Future<List<double>> _samples(
  WidgetTester tester,
  String text, {
  int frames = 24,
}) async {
  final ys = [_top(tester, text)];
  for (var i = 0; i < frames; i++) {
    await tester.pump(_frame);
    ys.add(_top(tester, text));
  }
  return ys;
}

/// The shape of one slide: [ys] (from [_samples]) starts at [from], moves
/// monotonically towards [to] through several frames in between, is still
/// short of it at frame [movingAt] and has reached it by frame [doneBy].
void _expectSlide(
  List<double> ys, {
  required double from,
  required double to,
  required int movingAt,
  required int doneBy,
}) {
  expect(from, isNot(closeTo(to, 1)), reason: 'nothing to slide');
  expect(ys.first, closeTo(from, 0.5), reason: 'first frame: $ys');
  final down = to > from;
  for (var i = 1; i < ys.length; i++) {
    expect(
      down ? ys[i] >= ys[i - 1] - 0.01 : ys[i] <= ys[i - 1] + 0.01,
      isTrue,
      reason: 'not monotonic at frame $i: $ys',
    );
  }
  final between = ys.where(
    (y) =>
        down ? y > from + 0.5 && y < to - 0.5 : y < from - 0.5 && y > to + 0.5,
  );
  expect(between.length, greaterThanOrEqualTo(4), reason: 'frames: $ys');
  expect(ys[movingAt], isNot(closeTo(to, 0.5)), reason: 'ended early: $ys');
  for (final y in ys.skip(doneBy)) {
    expect(y, closeTo(to, 0.5), reason: 'not done by frame $doneBy: $ys');
  }
}

/// 150 ms: still moving at 112 ms, done by 160 ms.
const _short = (movingAt: 7, doneBy: 10);

/// 300 ms: still moving at 224 ms (so not 150 ms), done by 304 ms.
const _long = (movingAt: 14, doneBy: 19);

void main() {
  testWidgets('added task pushes rows below down over 300 ms', (tester) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    final app = await pumpVelvet(tester, engine);
    final bravo = _top(tester, 'Bravo');
    final charlie = _top(tester, 'Charlie');

    _show(engine, ['Alpha', 'New', 'Bravo', 'Charlie']);
    app.views.refresh();
    await tester.pump();
    // The new row shows in place at once.
    expect(_top(tester, 'New'), closeTo(bravo, 0.5));
    final ys = await _samples(tester, 'Bravo');
    _expectSlide(
      ys,
      from: bravo,
      to: charlie,
      movingAt: _long.movingAt,
      doneBy: _long.doneBy,
    );
    expect(_top(tester, 'New'), closeTo(bravo, 0.5));
  });

  testWidgets('the first tasks slide down 32 into an empty list', (
    tester,
  ) async {
    final engine = _engine([]);
    final app = await pumpVelvet(tester, engine);
    expect(find.text('No tasks yet'), findsOneWidget);

    _show(engine, ['Alpha', 'Bravo']);
    app.views.refresh();
    await tester.pump();
    final a = [_top(tester, 'Alpha')];
    final b = [_top(tester, 'Bravo')];
    for (var i = 0; i < 24; i++) {
      await tester.pump(_frame);
      a.add(_top(tester, 'Alpha'));
      b.add(_top(tester, 'Bravo'));
    }
    final alpha = a.last, bravo = b.last;
    _expectSlide(
      a,
      from: alpha - 32,
      to: alpha,
      movingAt: _long.movingAt,
      doneBy: _long.doneBy,
    );
    _expectSlide(
      b,
      from: bravo - 32,
      to: bravo,
      movingAt: _long.movingAt,
      doneBy: _long.doneBy,
    );

    // Rows added after that push the others down as usual.
    _show(engine, ['New', 'Alpha', 'Bravo']);
    app.views.refresh();
    await tester.pump();
    expect(_top(tester, 'New'), closeTo(alpha, 0.5));
    await tester.pumpAndSettle();
  });

  testWidgets('move to top slides both rows over 150 ms', (tester) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    final app = await pumpVelvet(tester, engine);
    final alpha = _top(tester, 'Alpha');
    final bravo = _top(tester, 'Bravo');

    _show(engine, ['Bravo', 'Alpha', 'Charlie']);
    app.views.refresh();
    await tester.pump();
    final a = [_top(tester, 'Alpha')];
    final b = [_top(tester, 'Bravo')];
    for (var i = 0; i < 24; i++) {
      await tester.pump(_frame);
      a.add(_top(tester, 'Alpha'));
      b.add(_top(tester, 'Bravo'));
    }
    _expectSlide(
      a,
      from: alpha,
      to: bravo,
      movingAt: _short.movingAt,
      doneBy: _short.doneBy,
    );
    _expectSlide(
      b,
      from: bravo,
      to: alpha,
      movingAt: _short.movingAt,
      doneBy: _short.doneBy,
    );
  });

  testWidgets('a change from the engine (sync) slides too', (tester) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    await pumpVelvet(tester, engine);
    final bravo = _top(tester, 'Bravo');
    final charlie = _top(tester, 'Charlie');

    // Another device deleted Bravo: the engine says it changed.
    _show(engine, ['Alpha', 'Charlie']);
    engine.emitChange(2);
    await tester.pump();
    _expectSlide(
      await _samples(tester, 'Charlie'),
      from: charlie,
      to: bravo,
      movingAt: _short.movingAt,
      doneBy: _short.doneBy,
    );
  });

  testWidgets('mid-slide change continues from the painted place', (
    tester,
  ) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    final app = await pumpVelvet(tester, engine);
    final alpha = _top(tester, 'Alpha');

    _show(engine, ['New', 'Alpha', 'Bravo', 'Charlie']);
    app.views.refresh();
    await tester.pump();
    for (var i = 0; i < 6; i++) {
      await tester.pump(_frame);
    }
    final painted = _top(tester, 'Alpha');
    expect(painted, greaterThan(alpha + 1), reason: 'not sliding yet');

    // The new row goes again (say, a sync) while Alpha is on its way down.
    _show(engine, ['Alpha', 'Bravo', 'Charlie']);
    app.views.refresh();
    await tester.pump();
    final ys = await _samples(tester, 'Alpha');
    _expectSlide(
      ys,
      from: painted,
      to: alpha,
      movingAt: _short.movingAt,
      doneBy: _short.doneBy,
    );
  });

  testWidgets('returning from the detail screen after a move closes the gap '
      'as the list shows', (tester) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    await pumpVelvet(tester, engine);
    // Where each row was last drawn (its layer's offset), in row heights: a
    // frame that lays the list out without drawing it shows nothing new, and
    // the page transition's zoom doesn't count.
    RenderRepaintBoundary row(String t) => tester.renderObject(
      find
          .descendant(
            of: find.byKey(ValueKey(t)),
            matching: find.byType(RepaintBoundary),
          )
          .first,
    );
    double drawn(String t) => (row(t).debugLayer! as OffsetLayer).offset.dy;
    double gap() =>
        (drawn('Charlie') - drawn('Alpha')) / row('Alpha').size.height;
    final before = gap();

    await tester.tap(find.text('Bravo'));
    await tester.pumpAndSettle();
    // Move Bravo to Errands from the detail screen.
    _show(engine, ['Alpha', 'Charlie']);
    await tester.tap(find.text('My Tasks'));
    await tester.pumpAndSettle();
    await tester.tap(
      find.descendant(
        of: find.byType(BottomSheet),
        matching: find.text('Errands'),
      ),
    );
    await tester.pumpAndSettle();
    expect(engine.commands.whereType<CommandDto_MoveTask>(), hasLength(1));
    // The list is covered: whatever the time spent here, nothing plays yet.
    await tester.pump(const Duration(seconds: 1));

    await tester.binding.handlePopRoute();
    // From the first frame the list shows again: gap (in row heights, so the
    // page transition's zoom doesn't count) closes from where it was.
    final gaps = <double>[];
    for (var i = 0; i < 40; i++) {
      await tester.pump(_frame);
      if (find.text('Alpha').evaluate().isNotEmpty) gaps.add(gap());
    }
    await tester.pumpAndSettle();
    final after = gap();
    expect(gaps.length, greaterThan(10));
    expect(gaps.first, closeTo(before, 0.05), reason: '$gaps');
    for (var i = 1; i < gaps.length; i++) {
      expect(gaps[i], lessThanOrEqualTo(gaps[i - 1] + 0.01), reason: '$gaps');
    }
    expect(
      gaps.where((g) => g < before - 0.05 && g > after + 0.05).length,
      greaterThanOrEqualTo(4),
      reason: '$gaps',
    );
    expect(after, lessThan(before - 0.5));
    expect(gaps.last, closeTo(after, 0.01));
  });

  testWidgets('unstarring on Starred closes the gap over 150 ms', (
    tester,
  ) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie'])
      ..starredResult = [
        item('Star A', starred: true),
        item('Star B', starred: true),
        item('Star C', starred: true),
      ];
    final app = await pumpVelvet(tester, engine);
    await tester.tap(find.byIcon(Icons.star).first);
    await tester.pumpAndSettle();
    final b = _top(tester, 'Star B');
    final c = _top(tester, 'Star C');

    engine.starredResult = [
      item('Star A', starred: true),
      item('Star C', starred: true),
    ];
    app.views.refresh();
    await tester.pump();
    _expectSlide(
      await _samples(tester, 'Star C'),
      from: c,
      to: b,
      movingAt: _short.movingAt,
      doneBy: _short.doneBy,
    );
  });

  testWidgets('reduced motion: rows jump at once', (tester) async {
    tester.platformDispatcher.accessibilityFeaturesTestValue =
        FakeAccessibilityFeatures(disableAnimations: true);
    addTearDown(tester.platformDispatcher.clearAccessibilityFeaturesTestValue);
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    final app = await pumpVelvet(tester, engine);
    final charlie = _top(tester, 'Charlie');
    final bravo = _top(tester, 'Bravo');

    _show(engine, ['Alpha', 'New', 'Bravo', 'Charlie']);
    app.views.refresh();
    await tester.pump();
    expect(_top(tester, 'Bravo'), closeTo(charlie, 0.5));
    expect(_top(tester, 'New'), closeTo(bravo, 0.5));
    expect(tester.binding.transientCallbackCount, 0);
  });

  testWidgets('headings slide with their rows', (tester) async {
    final s = _summary(SortModeDto.date);
    List<TaskNodeDto> open(bool extra) => [
      node(item('Now'), const [], const HeadingDto.today()),
      if (extra) node(item('Also now')),
      node(item('Soon'), const [], const HeadingDto.tomorrow()),
    ];
    final engine = FakeEngineApi()
      ..listsResult = [s]
      ..views[_mine] = view(s, open: open(false));
    final app = await pumpVelvet(tester, engine);
    final tomorrow = _top(tester, 'Tomorrow');
    final soon = _top(tester, 'Soon');

    engine.views[_mine] = view(s, open: open(true));
    app.views.refresh();
    await tester.pump();
    final h = [_top(tester, 'Tomorrow')];
    final r = [_top(tester, 'Soon')];
    for (var i = 0; i < 24; i++) {
      await tester.pump(_frame);
      h.add(_top(tester, 'Tomorrow'));
      r.add(_top(tester, 'Soon'));
    }
    final moved = _top(tester, 'Tomorrow') - tomorrow;
    _expectSlide(
      h,
      from: tomorrow,
      to: tomorrow + moved,
      movingAt: _long.movingAt,
      doneBy: _long.doneBy,
    );
    // The heading and its row move as one.
    for (var i = 0; i < h.length; i++) {
      expect(r[i] - h[i], closeTo(soon - tomorrow, 0.5));
    }
  });

  testWidgets('drag and drop still lands without a second slide', (
    tester,
  ) async {
    final engine = _engine(['Alpha', 'Bravo', 'Charlie']);
    await pumpVelvet(tester, engine);
    final alpha = _top(tester, 'Alpha');
    final charlie = _top(tester, 'Charlie');
    final start = tester.getCenter(find.text('Alpha'));
    final dest = tester.getCenter(find.text('Charlie'));
    final g = await tester.startGesture(start);
    await tester.pump(const Duration(milliseconds: 700));
    for (var i = 1; i <= 8; i++) {
      await g.moveTo(start + (dest - start) * (i / 8));
      await tester.pump(_frame);
    }
    // The engine moves Alpha below Charlie.
    _show(engine, ['Bravo', 'Charlie', 'Alpha']);
    await g.up();
    final ys = await _samples(tester, 'Alpha');
    expect(engine.commands.whereType<CommandDto_MoveTask>(), hasLength(1));
    // Alpha lands at its new place at once: no frame in between.
    expect(ys.last, closeTo(charlie, 0.5));
    for (final y in ys) {
      expect(
        (y - alpha).abs() < 0.5 || (y - charlie).abs() < 0.5,
        isTrue,
        reason: '$ys',
      );
    }
  });

  testWidgets('rows not built are not animated', (tester) async {
    final ids = [for (var i = 0; i < 2000; i++) 'Task $i'];
    final engine = _engine(ids);
    final app = await pumpVelvet(tester, engine);
    final scroll = tester.state<ScrollableState>(find.byType(Scrollable).last);
    scroll.position.jumpTo(scroll.position.maxScrollExtent);
    await tester.pumpAndSettle();
    expect(find.text('Task 1999'), findsOneWidget);
    expect(find.text('Task 0'), findsNothing);

    // The first two swap places, far above the screen.
    _show(engine, ['Task 1', 'Task 0', ...ids.skip(2)]);
    app.views.refresh();
    await tester.pump();
    expect(tester.binding.transientCallbackCount, 0);

    // Back at the top they show in their places at once: the old places of
    // rows that weren't built are forgotten.
    scroll.position.jumpTo(0);
    await tester.pump();
    expect(_top(tester, 'Task 1'), lessThan(_top(tester, 'Task 0')));
    expect(tester.binding.transientCallbackCount, 0);
  });
}
