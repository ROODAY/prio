import React from "react";
import { Task, Tag, View } from "../../entities";
import { SortBy } from "../../types";

/**
 * Abstracts away the data layer so that the business logic can focus on working with just task objects.
 */
export default interface StorageLayer {
  addTask(task: Task): Promise<void>;

  addView(view: View): Promise<void>;

  addTag(tag: Tag): Promise<void>;

  getAllTasks(): Promise<Task[]>;

  getAllTags(): Promise<Tag[]>;

  getAllViews(): Promise<View[]>;

  getTagbyName(name: string): Promise<Tag | null>;

  getOrAddTagByName(name: string): Promise<Tag>;

  getViewByName(name: string): Promise<View | null>;

  getTaskById(id: string): Promise<Task | null>;

  getViewById(id: string): Promise<View | null>;

  updateTask(task: Task): Promise<void>;

  updateTasks(tasks: Task[]): Promise<void>;

  updateView(view: View): Promise<void>;

  updateViewSortBy(id: string, sortBy: SortBy): Promise<void>;

  deleteTaskById(id: string): Promise<void>;

  deleteAllTasks(): Promise<void>;

  importTasks(tasks: Task[]): Promise<void>;

  erase(): Promise<void>;
}

export const StorageLayerContext = React.createContext<
  StorageLayer | undefined
>(undefined);
