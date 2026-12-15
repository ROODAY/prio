/**
 * Each Playwright worker has its own velvet-server and its own preview of the app (whose `/sync` proxy goes to that
 * server), so workers never share an origin or a server. Worker 0 has 8080 (or `VELVET_SYNC_PORT`) and 4173, the next
 * one the port after each.
 */
export const workers = Number(process.env.VELVET_E2E_WORKERS ?? "2");
export const syncPortOf = (worker: number): string => String(Number(process.env.VELVET_SYNC_PORT ?? "8080") + worker);
export const appUrlOf = (worker: number): string => `http://127.0.0.1:${4173 + worker}`;
