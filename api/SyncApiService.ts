import { DiffPatchSyncClient } from "@w11k/diff-patch-sync/dist/client/diff-patch-sync-client";
import { EditsDTO } from "@w11k/diff-patch-sync/dist/core/diff-patch-sync-interfaces";
import { Observable, of } from "rxjs";
import { LocalStoreApiService } from "./LocalStoreApiService";
import { Task } from '../types';
import React from "react";
import { bind } from "@react-rxjs/core";

export class SyncApiService {
  client: DiffPatchSyncClient<Task>;
  //syncedTasks: Observable<Task[]>;

  constructor(private api: any, private localStore: LocalStoreApiService) {
    this.client = new DiffPatchSyncClient<Task>(this.syncWithRemoteCallback, localStore);
    this.client.initData()//.then(_ => this.client.syncPeriodically(2000));
    //this.syncedTasks = this.client.subscribeToChanges();
    //this.client.sync();
  }

  getAllTasks(): Observable<Task[]> {
    return this.client.subscribeToChanges();
  }

  createTask(task: Task): Observable<Task[]> {
    this.client.create(task);
    return of([]);
  }

  deleteTaskById(taskId: string): Observable<Task[]> {
    this.client.removeById(taskId);
    return of([]);
  }

  updateTask(task: Task): Observable<Task[]> {
    const updatedItem = {
      ...task,
      updatedAt: new Date().toISOString(),
    };

    this.client.updateById(task.id, updatedItem);
    return of([]);
  }

  syncWithRemoteCallback = async (clientMessage: EditsDTO): Promise<EditsDTO> => {
    return await {} as EditsDTO;
    //return await this.api.syncWithRemote(clientMessage);
  };
}

const syncApiService: SyncApiService = new SyncApiService(true, new LocalStoreApiService());

type TasksContextType = {
  tasks: Task[];
  setTasks: React.Dispatch<React.SetStateAction<Task[]>>
}

export const TasksContext = React.createContext<TasksContextType>({
  tasks: [],
  setTasks: () => { },
})
export const [useTasks] = bind(syncApiService.client.subscribeToChanges(), []);
export const SyncApiServiceContext = React.createContext<SyncApiService>(syncApiService)
