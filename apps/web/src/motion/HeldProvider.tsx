import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import type { TaskItem } from "../core/generated/TaskItem";
import type { TaskNode } from "../core/generated/TaskNode";
import { MOTION, reducedMotion } from "../lib/motion";
import type { Held } from "./held";

type HeldApi = {
  /** Tasks completed here and still kept on screen, by id. The same map for every card, so each card showing the task keeps it. */
  held: ReadonlyMap<string, Held>;
  /**
   * Keeps `item` on screen for `MOTION.hold` from now. Call with `successor` null at the click; once the `Complete`
   * command answers, call again with its successor, which adds it to the hold already running (its timing unchanged).
   * Does nothing with reduced motion.
   */
  hold(item: TaskItem, successor: string | null): void;
  release(id: string): void;
  /**
   * Each card's last rows (with its copies), by card id, so a card drawn anew during a hold (the other page of the board)
   * still knows where a held task was.
   */
  lastRows: Map<string, TaskNode[]>;
};

const NONE: ReadonlyMap<string, Held> = new Map();

type Actions = Pick<HeldApi, "hold" | "release">;

const HeldContext = createContext<HeldApi>({ held: NONE, hold: () => {}, release: () => {}, lastRows: new Map() });
const ActionsContext = createContext<Actions>({ hold: () => {}, release: () => {} });

export function useHeld(): HeldApi {
  return useContext(HeldContext);
}

/** `hold` and `release` only: the same object on every draw, so rows that use it aren't drawn again when a hold starts or ends. */
export function useHold(): Actions {
  return useContext(ActionsContext);
}

const without = (m: ReadonlyMap<string, Held>, id: string) => {
  if (!m.has(id)) return m;
  const out = new Map(m);
  out.delete(id);
  return out;
};

/** The board's completed rows kept on screen for a moment (see `withHeld`). */
export function HeldProvider({ children }: { children: ReactNode }) {
  const [held, setHeld] = useState<ReadonlyMap<string, Held>>(NONE);
  const [lastRows] = useState(() => new Map<string, TaskNode[]>());

  const release = useCallback((id: string) => setHeld((m) => without(m, id)), []);

  const hold = useCallback((item: TaskItem, successor: string | null) => {
    if (reducedMotion()) return;
    if (successor !== null) {
      setHeld((m) => {
        const cur = m.get(item.id);
        return cur ? new Map(m).set(item.id, { ...cur, successor }) : m;
      });
      return;
    }
    const until = Date.now() + MOTION.hold;
    setHeld((m) => new Map(m).set(item.id, { item, until, successor: null }));
    // Only this hold's end: completing the task again (after an undo) starts a hold of its own.
    setTimeout(() => setHeld((m) => (m.get(item.id)?.until === until ? without(m, item.id) : m)), MOTION.hold);
  }, []);

  const actions = useMemo(() => ({ hold, release }), [hold, release]);
  const value = useMemo(() => ({ held, hold, release, lastRows }), [held, hold, release, lastRows]);
  return (
    <ActionsContext.Provider value={actions}>
      <HeldContext.Provider value={value}>{children}</HeldContext.Provider>
    </ActionsContext.Provider>
  );
}
