import React from "react";
import { Task, Tag, View } from "../../entities";

/**
 * Abstracts away the data layer so that the business logic can focus on working with just task objects.
 */
export default interface StorageLayer {
  addTask(task: Task): Promise<void>;

  addView(view: View): Promise<void>;

  getAllTasks(): Promise<Task[]>;

  getAllTags(): Promise<Tag[]>;

  getAllViews(): Promise<View[]>;

  getTaskById(id: string): Promise<Task | null>;

  updateTask(task: Task): Promise<void>;

  deleteTaskById(id: string): Promise<void>;

  deleteAllTasks(): Promise<void>;

  importTasks(tasks: Task[]): Promise<void>;
}

export const StorageLayerContext = React.createContext<
  StorageLayer | undefined
>(undefined);
