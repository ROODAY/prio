import { Repo, DocHandle, StorageAdapter } from "@automerge/automerge-repo/slim";
import type { DocumentId } from "@automerge/automerge-repo/slim";
import { AppDoc } from "../models";

/**
 * Fixed document URL for single document approach
 */
export const DOCUMENT_URL = "automerge:single-doc" as DocumentId;

/**
 * DocumentManager handles Automerge Repo initialization and document access
 *
 * This manages the single AppDoc that contains all app state (tasks, tags, views).
 * 
 * Note: This is a reference implementation. Each platform should implement its own
 * DocumentManager using platform-native Automerge bindings and storage adapters.
 */
export class DocumentManager {
  private repo: Repo;
  private docHandle: DocHandle<AppDoc> | null = null;
  private initPromise: Promise<DocHandle<AppDoc>>;

  /**
   * @param storageAdapter - Platform-specific storage adapter (e.g., IndexedDB for web, SQLite for React Native)
   *                        If not provided, uses in-memory storage (for testing/reference only)
   */
  constructor(storageAdapter?: StorageAdapter) {
    // Initialize document (get or create) - this will wait for WASM
    this.initPromise = this.initialize(storageAdapter);
  }

  private async initialize(storageAdapter?: StorageAdapter): Promise<DocHandle<AppDoc>> {
    try {
      // Ensure DOMException is available (polyfill for Node.js environments)
      if (typeof globalThis.DOMException === "undefined") {
        class DOMExceptionPolyfill extends Error {
          constructor(message: string, name: string = "DOMException") {
            super(message);
            this.name = name;
          }
        }
        globalThis.DOMException = DOMExceptionPolyfill as any;
      }

      // Initialize Repo with provided storage adapter, or in-memory for reference
      const repoConfig: { storage?: StorageAdapter; network?: any[] } = {};
      if (storageAdapter) {
        repoConfig.storage = storageAdapter;
      }
      // No network adapter in Phase 1
      repoConfig.network = [];

      this.repo = new Repo(repoConfig);

      // Initialize document (get or create)
      return await this.initializeDocument();
    } catch (error) {
      console.error("Error in DocumentManager initialization:", error);
      throw error;
    }
  }

  /**
   * Get or create the single AppDoc document
   */
  private async initializeDocument(): Promise<DocHandle<AppDoc>> {
    // Try to find existing document (returns a promise)
    let handle = await this.repo.find<AppDoc>(DOCUMENT_URL);

    // If not found, create new document (also returns a promise)
    if (!handle) {
      handle = await this.repo.create<AppDoc>({
        tasks: {},
        tags: {},
        views: {},
        metadata: {
          version: 1,
        },
      });
    }

    // Wait for document to be ready
    await handle.whenReady();

    this.docHandle = handle;
    return handle;
  }

  /**
   * Get the document handle (waits for initialization if needed)
   */
  async getDocHandle(): Promise<DocHandle<AppDoc>> {
    if (this.docHandle) {
      return this.docHandle;
    }
    const handle = await this.initPromise;
    this.docHandle = handle;
    return handle;
  }

  /**
   * Get the current document state (waits for initialization if needed)
   */
  async getDoc(): Promise<AppDoc> {
    const handle = await this.getDocHandle();
    return handle.docSync();
  }

  /**
   * Get the Repo instance (for advanced use cases)
   */
  getRepo(): Repo {
    return this.repo;
  }
}
