import StorageLayer from "../StorageLayer";
import { DataSource, Repository } from 'typeorm/browser';

import Task from "../../../entities/Task";

export class SQLiteStorageLayer implements StorageLayer {
  private taskRepository: Repository<Task>;

  constructor(dataSource: DataSource) {
    this.taskRepository = dataSource.getRepository(Task);
  }

  async addTask(task: Task): Promise<void> {
    await this.taskRepository.save(task);
  }

  async getAllTasks(): Promise<Task[]> {
    return await this.taskRepository.find() ?? [];
  }

  async getTaskById(id: string): Promise<Task | null> {
    return await this.taskRepository.findOneBy({ id: id });
  }

  async updateTask(task: Task): Promise<void> {
    await this.taskRepository.save(task);
  }

  async deleteTaskById(id: string): Promise<void> {
    await this.taskRepository.delete({ id: id });
  }

  async deleteAllTasks(): Promise<void> {
    await this.taskRepository.clear();
  }

  async importTasks(tasks: Task[]): Promise<void> {
    await this.taskRepository.save(tasks);
  }
}


const SQLiteStorageLayerFactory = async (): Promise<SQLiteStorageLayer> => {
  const dataSource = new DataSource({
    database: "prioTasks",
    driver: require('expo-sqlite'),
    entities: [
      Task
    ],
    synchronize: true,
    type: "expo",
  })
  await dataSource.initialize();
  return new SQLiteStorageLayer(dataSource);
}

export default SQLiteStorageLayerFactory;
