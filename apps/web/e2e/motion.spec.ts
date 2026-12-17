// Rows slide into place: after a change, each row that moved slides from where it was on screen to its new place.
// These tests sample every row's top on each animation frame and check the shape of the motion (monotonic, with frames
// in between, finished within a bound with slack), not exact times.
import type { Locator, Page } from "@playwright/test";
import type { Command } from "../src/core/generated/Command";
import type { CommandOutput } from "../src/core/generated/CommandOutput";
import type { ListKey } from "../src/core/generated/ListKey";
import { expect, openApp, pairedDevice, settle, test } from "./fixtures";

const exec = (page: Page, command: Command) => page.evaluate((c) => window.__velvet!.call<CommandOutput>({ op: "exec", command: c }), command);
const sync = (page: Page) => page.evaluate(() => window.__velvet!.call({ op: "sync" }));

async function addTask(page: Page, title: string, list: ListKey = "MyTasks"): Promise<string> {
  const out = await exec(page, { AddTask: { list, parent: null, title, details: "", when: null, deadline: null, starred: false, repeat: null } });
  return (out as { Task: string }).Task;
}

/** Adds the titles so that they show in the given order (a new task goes to the top). */
async function addShown(page: Page, titles: string[], list: ListKey = "MyTasks"): Promise<Record<string, string>> {
  const ids: Record<string, string> = {};
  for (const t of [...titles].reverse()) ids[t] = await addTask(page, t, list);
  return ids;
}

const card = (page: Page, name = "My Tasks") => page.getByRole("region", { name });
const rowTitles = (scope: Locator) => scope.getByTestId("task-title");
const row = (scope: Locator, title: string) => scope.getByTestId("task-row").filter({ has: scope.page().getByTestId("task-title").filter({ hasText: new RegExp(`^${title}$`) }) });

type Frame = { t: number; order: string[]; tops: Record<string, number> };

/** Records each animation frame: when, the rows' titles in page order, and each row's top on screen. */
async function track(page: Page) {
  await settle(page);
  await page.evaluate(() => {
    const frames: Frame[] = [];
    let on = true;
    const look = () => {
      if (!on) return;
      const tops: Record<string, number> = {};
      const order: string[] = [];
      for (const el of document.querySelectorAll<HTMLElement>("[role=list] [data-testid=task-row]")) {
        const title = el.querySelector("[data-testid=task-title]")!.textContent!;
        order.push(title);
        tops[title] = el.getBoundingClientRect().top;
      }
      frames.push({ t: performance.now(), order, tops });
      requestAnimationFrame(look);
    };
    look();
    Object.assign(window, { __frames: () => ((on = false), frames) });
  });
}

/** Stops recording (after `ms`, so the slides started have ended) and returns the frames. */
async function frames(page: Page, ms = 700): Promise<Frame[]> {
  await page.waitForTimeout(ms);
  return page.evaluate(() => (window as unknown as { __frames(): Frame[] }).__frames());
}

/** The first frame whose rows differ from the first frame's: the frame the list shows the change. */
const changedAt = (fs: Frame[]) => fs.findIndex((f) => f.order.join("\n") !== fs[0]!.order.join("\n"));

/**
 * How `title` moved from the frame the list showed the change (`from`: its top just before; `to`: its top at the end):
 * the frames strictly in between, whether it only ever went one way, and how long until it reached `to` for good.
 */
function motion(fs: Frame[], title: string, at = changedAt(fs)) {
  expect(at, "the list changed while recording").toBeGreaterThan(0);
  const from = fs[at - 1]!.tops[title]!;
  const after = fs.slice(at).filter((f) => title in f.tops);
  const to = after.at(-1)!.tops[title]!;
  const tops = after.map((f) => f.tops[title]!);
  const dir = Math.sign(to - from);
  const between = tops.filter((y) => (y - from) * dir > 0.5 && (to - y) * dir > 0.5).length;
  const monotonic = tops.every((y, i) => i === 0 || (y - tops[i - 1]!) * dir >= -0.5) && (tops[0]! - from) * dir >= -0.5;
  const done = after.findIndex((_, k) => tops.slice(k).every((y) => Math.abs(y - to) < 0.5));
  return { from, to, between, monotonic, doneIn: after[done]!.t - fs[at]!.t, tops };
}

/** The largest step `title` made from one frame to the next, from the first frame on. */
function largestStep(fs: Frame[], title: string): number {
  const tops = fs.filter((f) => title in f.tops).map((f) => f.tops[title]!);
  return Math.max(0, ...tops.slice(1).map((y, i) => Math.abs(y - tops[i]!)));
}

const ROW = 32; // a one-line row's height

test.beforeEach(async ({ freshPage }) => {
  await freshPage.setViewportSize({ width: 1600, height: 1000 });
});

test("added task pushes the rows below down over about 300 ms", async ({ freshPage: page }) => {
  await openApp(page);
  await addShown(page, ["A", "B", "C"]);
  await expect(rowTitles(card(page))).toHaveText(["A", "B", "C"]);
  await track(page);
  await addTask(page, "New");
  const fs = await frames(page);
  for (const t of ["A", "B", "C"]) {
    const m = motion(fs, t);
    expect(m.to - m.from, t).toBeGreaterThanOrEqual(ROW - 1);
    expect(m.monotonic, `${t}: ${m.tops.join(", ")}`).toBe(true);
    expect(m.between, t).toBeGreaterThanOrEqual(10);
    expect(m.doneIn, t).toBeGreaterThan(200);
    expect(m.doneIn, t).toBeLessThanOrEqual(450);
  }
});

test("a task added to an empty list slides down into place", async ({ freshPage: page }) => {
  await openApp(page);
  await expect(card(page).getByTestId("task-row")).toHaveCount(0);
  await track(page);
  await addTask(page, "First");
  const fs = await frames(page);
  const tops = fs.filter((f) => "First" in f.tops).map((f) => f.tops.First!);
  const to = tops.at(-1)!;
  expect(to - tops[0]!, tops.join(", ")).toBeGreaterThan(ROW - 3);
  expect(to - tops[0]!, tops.join(", ")).toBeLessThan(ROW + 1);
  expect(tops.every((y, i) => i === 0 || y >= tops[i - 1]! - 0.5), tops.join(", ")).toBe(true);
  expect(tops.filter((y) => y > tops[0]! + 0.5 && y < to - 0.5).length).toBeGreaterThanOrEqual(10);
});

test("move to top slides both rows over about 150 ms", async ({ freshPage: page }) => {
  await openApp(page);
  const ids = await addShown(page, ["A", "B", "C"]);
  await track(page);
  await exec(page, { MoveTask: { id: ids.C!, to: { list: "MyTasks", parent: null, after: null } } });
  const fs = await frames(page);
  expect(fs.at(-1)!.order).toEqual(["C", "A", "B"]);
  const up = motion(fs, "C");
  expect(up.to - up.from).toBeLessThan(-2 * ROW + 1);
  for (const [t, m] of [["C", up], ["A", motion(fs, "A")]] as const) {
    expect(m.monotonic, `${t}: ${m.tops.join(", ")}`).toBe(true);
    expect(m.between, t).toBeGreaterThanOrEqual(4);
    expect(m.doneIn, t).toBeGreaterThan(80);
    expect(m.doneIn, t).toBeLessThanOrEqual(300);
  }
});

test("move to another list closes the old gap and opens the new one", async ({ freshPage: page }) => {
  await openApp(page);
  await exec(page, { CreateList: { name: "Other" } });
  const other = await page.evaluate(() => window.__velvet!.call<{ key: ListKey; name: string }[]>({ op: "lists" }).then((ls) => ls.find((l) => l.name === "Other")!.key));
  await addShown(page, ["X", "Y"], other);
  await addShown(page, ["A", "B", "C"]);
  await expect(rowTitles(card(page, "Other"))).toHaveText(["X", "Y"]);
  const r = row(card(page), "B");
  await r.hover();
  await r.getByRole("button", { name: "Task options" }).click();
  await track(page);
  await page.getByRole("menu").getByRole("menuitemradio", { name: "Other" }).click();
  const fs = await frames(page);
  expect(fs.at(-1)!.order).toEqual(["A", "C", "B", "X", "Y"]);
  const c = motion(fs, "C");
  expect(c.to - c.from).toBeLessThan(-ROW + 1);
  expect(c.monotonic, c.tops.join(", ")).toBe(true);
  expect(c.between).toBeGreaterThanOrEqual(4);
  expect(c.doneIn).toBeLessThanOrEqual(300);
  for (const t of ["X", "Y"]) {
    const m = motion(fs, t);
    expect(m.to - m.from, t).toBeGreaterThanOrEqual(ROW - 1);
    expect(m.monotonic, `${t}: ${m.tops.join(", ")}`).toBe(true);
    expect(m.between, t).toBeGreaterThanOrEqual(10);
    expect(m.doneIn, t).toBeLessThanOrEqual(450);
  }
  // The row that stayed above doesn't move. The web's existing message is the only one.
  expect(motion(fs, "A").between).toBe(0);
  await expect(page.getByTestId("snackbar")).toHaveText(/Task moved to Other/);
});

test("a change from sync slides too", async ({ freshPage: a }) => {
  await openApp(a);
  await addShown(a, ["A", "B"]);
  await sync(a);
  const b = await pairedDevice(a);
  try {
    await addTask(b, "Remote");
    await sync(b);
    await track(a);
    await sync(a);
    await expect(rowTitles(card(a))).toHaveText(["Remote", "A", "B"]);
    const fs = await frames(a);
    for (const t of ["A", "B"]) {
      const m = motion(fs, t);
      expect(m.to - m.from, t).toBeGreaterThanOrEqual(ROW - 1);
      expect(m.monotonic, `${t}: ${m.tops.join(", ")}`).toBe(true);
      expect(m.between, t).toBeGreaterThanOrEqual(10);
    }
  } finally {
    await b.context().close();
  }
});

test("a sync mid-slide continues from where the rows are", async ({ freshPage: a }) => {
  await openApp(a);
  await addShown(a, ["A", "B"]);
  await sync(a);
  const b = await pairedDevice(a);
  try {
    await addTask(b, "Remote");
    await sync(b);
    await track(a);
    // The sync starts the moment the local task shows, so it lands while the rows below are still sliding.
    await a.evaluate(() => {
      const wait = () => (document.body.textContent!.includes("Local") ? void window.__velvet!.call({ op: "sync" }) : requestAnimationFrame(wait));
      wait();
    });
    await addTask(a, "Local");
    await expect(rowTitles(card(a))).toHaveCount(4);
    const fs = await frames(a);
    const local = fs.findIndex((f) => f.order.includes("Local"));
    const remote = fs.findIndex((f) => f.order.includes("Remote"));
    expect(fs[remote]!.t - fs[local]!.t, "the sync landed mid-slide").toBeLessThan(300);
    for (const t of ["A", "B"]) {
      // Two rows' worth of slide in all, never a jump of a row's height from one frame to the next.
      expect(largestStep(fs, t), t).toBeLessThan(ROW / 2);
      const tops = fs.map((f) => f.tops[t]!);
      expect(tops.at(-1)! - tops[0]!, t).toBeGreaterThanOrEqual(2 * ROW - 1);
    }
  } finally {
    await b.context().close();
  }
});

test("reduced motion: rows jump at once", async ({ freshPage: page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await openApp(page);
  await addShown(page, ["A", "B"]);
  await track(page);
  await addTask(page, "New");
  const fs = await frames(page);
  for (const t of ["A", "B"]) {
    const m = motion(fs, t);
    expect(m.to - m.from, t).toBeGreaterThanOrEqual(ROW - 1);
    expect(m.between, t).toBe(0);
    expect(m.doneIn, t).toBe(0);
  }
});

test("dropping a dragged row doesn't animate it twice", async ({ freshPage: page }) => {
  await openApp(page);
  await addShown(page, ["A", "B", "C"]);
  await settle(page);
  const c = card(page);
  const s = (await row(c, "A").boundingBox())!;
  const t = (await row(c, "C").boundingBox())!;
  await page.mouse.move(s.x + 150, s.y + s.height / 2);
  await page.mouse.down();
  await page.mouse.move(s.x + 150, s.y + s.height / 2 + 8, { steps: 4 });
  await page.mouse.move(s.x + 150, t.y + t.height * 0.7, { steps: 20 });
  await expect(row(c, "C").locator("xpath=ancestor-or-self::*[@data-drop-over]")).toHaveCount(1);
  await page.evaluate(() => new Promise<void>((r) => requestAnimationFrame(() => requestAnimationFrame(() => r()))));
  await track(page);
  await page.mouse.up();
  const fs = await frames(page);
  expect(fs.at(-1)!.order).toEqual(["B", "C", "A"]);
  // From the release on, the dropped row and the rows it passed only ever get closer to their new places.
  for (const t of ["A", "B", "C"]) {
    const final = fs.at(-1)!.tops[t]!;
    const away = fs.map((f) => Math.abs(f.tops[t]! - final));
    const back = away.findIndex((d, i) => i > 0 && d > away[i - 1]! + 0.5);
    expect(back, `${t}: ${away.map((d) => d.toFixed(1)).join(", ")}`).toBe(-1);
  }
});

test("resize does not animate later", async ({ freshPage: page }) => {
  await openApp(page);
  const long = "A long title that wraps onto more lines when the card gets narrower, ".repeat(3).trim();
  await addShown(page, [long, "Below", "Last"]);
  await expect(rowTitles(card(page))).toHaveCount(3);
  await settle(page);
  const before = (await row(card(page), "Below").boundingBox())!.y;
  await page.setViewportSize({ width: 700, height: 1000 });
  await expect.poll(async () => (await row(card(page), "Below").boundingBox())!.y).toBeGreaterThan(before + 10);
  await page.waitForTimeout(100);
  await track(page);
  // Nothing above "Last" moves when it's completed.
  await row(card(page), "Last").getByRole("button", { name: "Mark complete" }).click();
  await expect(rowTitles(card(page))).toHaveCount(2);
  const fs = await frames(page);
  for (const t of [long, "Below"]) expect(largestStep(fs, t), t).toBe(0);
});

test("off-screen rows are not measured", async ({ freshPage: page }) => {
  test.setTimeout(120_000);
  await page.setViewportSize({ width: 1600, height: 800 });
  await openApp(page);
  const items = Array.from({ length: 2000 }, (_, i) => ({ kind: "tasks#task", id: `T${i}`, title: `Task ${i}`, status: "needsAction", updated: "2026-01-01T00:00:00.000Z" }));
  await exec(page, { ImportGoogle: { json: JSON.stringify({ kind: "tasks#taskLists", items: [{ kind: "tasks#tasks", id: "L0", title: "My Tasks", items }] }) } });
  await expect(page.getByTestId("task-row")).toHaveCount(2000, { timeout: 60_000 });
  // Scrolled to the bottom: only the last rows are within a screen of the viewport.
  await card(page).getByTestId("task-row").last().scrollIntoViewIfNeeded();
  await page.waitForTimeout(300);
  await page.evaluate(() => {
    const calls: { top: number }[] = [];
    const animate = Element.prototype.animate;
    Element.prototype.animate = function (this: Element, ...args: Parameters<Element["animate"]>) {
      calls.push({ top: this.getBoundingClientRect().top });
      return animate.apply(this, args);
    };
    Object.assign(window, { __calls: calls });
  });
  await addTask(page, "New at the top");
  await expect(rowTitles(card(page)).first()).toHaveText("New at the top");
  await page.waitForTimeout(300);
  const calls = await page.evaluate(() => (window as unknown as { __calls: { top: number }[] }).__calls);
  const vh = 800;
  // The rows at the bottom slide (so the check below isn't empty), those further than a screen away don't.
  expect(calls.filter((c) => c.top > -vh && c.top < 2 * vh).length).toBeGreaterThan(0);
  expect(calls.filter((c) => c.top <= -vh || c.top >= 2 * vh)).toEqual([]);
});

test("filling an empty list with 2,000 tasks slides only the rows near the screen", async ({ freshPage: page }) => {
  test.setTimeout(120_000);
  await page.setViewportSize({ width: 1600, height: 800 });
  await openApp(page);
  await expect(card(page).getByTestId("task-row")).toHaveCount(0);
  await page.evaluate(() => {
    const calls: { top: number }[] = [];
    const animate = Element.prototype.animate;
    Element.prototype.animate = function (this: Element, ...args: Parameters<Element["animate"]>) {
      if (this.closest("[role=list]")) calls.push({ top: this.getBoundingClientRect().top });
      return animate.apply(this, args);
    };
    Object.assign(window, { __calls: calls });
  });
  const items = Array.from({ length: 2000 }, (_, i) => ({ kind: "tasks#task", id: `T${i}`, title: `Task ${i}`, status: "needsAction", updated: "2026-01-01T00:00:00.000Z" }));
  await exec(page, { ImportGoogle: { json: JSON.stringify({ kind: "tasks#taskLists", items: [{ kind: "tasks#tasks", id: "L0", title: "My Tasks", items }] }) } });
  await expect(page.getByTestId("task-row")).toHaveCount(2000, { timeout: 60_000 });
  await page.waitForTimeout(300);
  const calls = await page.evaluate(() => (window as unknown as { __calls: { top: number }[] }).__calls);
  const vh = 800;
  // The first rows slide down into the empty card; those further than a screen away don't.
  expect(calls.filter((c) => c.top > -vh && c.top < 2 * vh).length).toBeGreaterThan(0);
  expect(calls.filter((c) => c.top <= -vh || c.top >= 2 * vh)).toEqual([]);
});

test("typing goes on while the editor opens", async ({ freshPage: page }) => {
  await openApp(page);
  await addShown(page, ["A"]);
  await card(page).getByRole("button", { name: "Add a task" }).click();
  await page.keyboard.type("Typed at once");
  await expect(page.getByPlaceholder("Title")).toHaveValue("Typed at once");
  await page.keyboard.press("Enter");
  await expect(rowTitles(card(page))).toHaveText(["Typed at once", "A"]);
});

test("the editor opens and closes with a 250 ms slide", async ({ freshPage: page }) => {
  await openApp(page);
  await addShown(page, ["A", "B"]);
  await track(page);
  await rowTitles(card(page)).first().click();
  await expect(page.getByTestId("task-editor")).toBeVisible();
  let fs = await frames(page);
  // While A's editor opens, B is pushed down smoothly.
  const opening = fs.slice(1).map((f) => f.tops.B!);
  const down = opening.filter((y, i) => i > 0 && y > opening[i - 1]! + 0.5).length;
  expect(down).toBeGreaterThanOrEqual(6);
  expect(largestStep(fs, "B")).toBeLessThan(ROW);
  await track(page);
  await page.keyboard.press("Escape");
  await expect(page.getByTestId("task-editor")).toHaveCount(0);
  fs = await frames(page);
  const m = motion(fs, "B", fs.findIndex((f) => "A" in f.tops));
  expect(m.to).toBeLessThan(m.from);
  expect(m.monotonic, m.tops.join(", ")).toBe(true);
  expect(m.between).toBeGreaterThanOrEqual(6);
  expect(m.doneIn).toBeLessThanOrEqual(400);
});
