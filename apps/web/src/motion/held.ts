import type { TaskItem } from "../core/generated/TaskItem";
import type { TaskNode } from "../core/generated/TaskNode";

/** A task completed here, kept on screen until `until` (ms, `Date.now()`); `successor` is its next occurrence, hidden meanwhile. */
export type Held = { item: TaskItem; until: number; successor: string | null };

const done = (t: TaskItem): TaskItem => (t.completed ? t : { ...t, completed: true });
const sameHeading = (a: TaskNode["heading"], b: TaskNode["heading"]) => a !== null && b !== null && JSON.stringify(a) === JSON.stringify(b);

/**
 * `next` with each held task that is missing from it put back where it was in `prev` (after the nearest earlier row of
 * `prev` that is still there), marked completed; successors of held tasks removed. A held task present in `next` (undo)
 * is not duplicated. A held top-level task comes back with the subtasks it had in `prev`. Returns `next` itself when
 * nothing changes, and a copy already in `prev` keeps its object.
 */
export function withHeld(prev: TaskNode[], next: TaskNode[], held: ReadonlyMap<string, Held>): TaskNode[] {
  if (held.size === 0) return next;
  const successors = new Set<string>();
  for (const h of held.values()) if (h.successor !== null) successors.add(h.successor);
  const inNext = new Set<string>();
  for (const n of next) {
    inNext.add(n.task.id);
    for (const s of n.subtasks) inNext.add(s.id);
  }
  const missing = (id: string) => held.has(id) && !inNext.has(id);
  const wanted = prev.some((n) => missing(n.task.id) || n.subtasks.some((s) => missing(s.id)));
  const hides = [...successors].some((id) => inNext.has(id));
  if (!wanted && !hides) return next;

  let out = next;
  if (hides)
    out = next
      .filter((n) => !successors.has(n.task.id))
      .map((n) => (n.subtasks.some((s) => successors.has(s.id)) ? { ...n, subtasks: n.subtasks.filter((s) => !successors.has(s.id)) } : n));
  if (!wanted) return out;
  out = [...out];

  // Top-level copies, in `prev`'s order, each after the nearest earlier row of `prev` that is in the result.
  let anchor = -1;
  for (const p of prev) {
    const at = out.findIndex((n) => n.task.id === p.task.id);
    if (at >= 0) {
      anchor = at;
      continue;
    }
    if (!missing(p.task.id)) continue;
    const subtasks = p.subtasks.filter((s) => !inNext.has(s.id));
    const copy: TaskNode =
      p.task.completed && subtasks.length === p.subtasks.length && subtasks.every((s) => s.completed) ? p : { ...p, task: done(p.task), subtasks: subtasks.map(done) };
    anchor += 1;
    out.splice(anchor, 0, copy);
    // The heading stays above the copy: the row that took it over in `next` gives it back.
    const after = out[anchor + 1];
    if (after && sameHeading(after.heading, copy.heading)) out[anchor + 1] = { ...after, heading: null };
  }

  // Subtask copies, under their parent when it is still shown, after the nearest earlier subtask that is.
  for (const p of prev) {
    if (!p.subtasks.some((s) => missing(s.id))) continue;
    const at = out.findIndex((n) => n.task.id === p.task.id);
    if (at < 0 || !inNext.has(p.task.id)) continue; // gone, or a copy that already has its subtasks
    const subtasks = [...out[at]!.subtasks];
    let after = -1;
    for (const s of p.subtasks) {
      const i = subtasks.findIndex((x) => x.id === s.id);
      if (i >= 0) after = i;
      else if (missing(s.id)) subtasks.splice(++after, 0, done(s));
    }
    out[at] = { ...out[at]!, subtasks };
  }
  return out;
}
