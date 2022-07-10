import React from "react";
import Task from "../../entities/Task";

/**
 * Abstracts away the data layer so that the business logic can focus on working with just task objects.
 */
export default interface StorageLayer {
  addTask(task: Task): Promise<void>;

  getAllTasks(): Promise<Task[]>;

  getTaskById(id: string): Promise<Task | null>;

  updateTask(task: Task): Promise<void>;

  deleteTaskById(id: string): Promise<void>;

  deleteAllTasks(): Promise<void>;

  importTasks(tasks: Task[]): Promise<void>;
}

export const StorageLayerContext = React.createContext<StorageLayer | undefined>(undefined);
