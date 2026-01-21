import StorageLayer from "../StorageLayer";
import { DataSource, Repository } from "typeorm/browser";

import * as Notifications from "expo-notifications";
import { Task, Tag, View } from "../../../entities";
import { SortBy } from "../../../types";

export class SQLiteStorageLayer implements StorageLayer {
  private taskRepository: Repository<Task>;
  private tagRepository: Repository<Tag>;
  private viewRepository: Repository<View>;

  constructor(dataSource: DataSource) {
    this.taskRepository = dataSource.getRepository(Task);
    this.tagRepository = dataSource.getRepository(Tag);
    this.viewRepository = dataSource.getRepository(View);
  }

  async scheduleTaskNotifications(task: Task): Promise<void> {
    if (task.due) {
      const schedulingOptions = {
        content: {
          title: task.title,
          body: task.description,
          sound: true,
          priority: Notifications.AndroidNotificationPriority.HIGH,
          color: "blue",
          data: {
            taskId: task.id,
          },
        },
        trigger: {
          date: task.due,
        },
      };
      task.dueNotificationId = await Notifications.scheduleNotificationAsync(
        schedulingOptions
      );
    }
  }

  async addTask(task: Task): Promise<void> {
    await this.scheduleTaskNotifications(task);
    await this.taskRepository.save(task);
  }

  async addView(view: View): Promise<void> {
    await this.viewRepository.save(view);
  }

  async addTag(tag: Tag): Promise<void> {
    await this.tagRepository.save(tag);
  }

  async getAllTasks(): Promise<Task[]> {
    return (await this.taskRepository.find()) ?? [];
  }

  async getAllTags(): Promise<Tag[]> {
    return (await this.tagRepository.find()) ?? [];
  }

  async getViewByName(name: string): Promise<View | null> {
    return await this.viewRepository.findOneBy({ name });
  }

  async getTagbyName(name: string): Promise<Tag | null> {
    return await this.tagRepository.findOneBy({ name });
  }

  async getOrAddTagByName(name: string): Promise<Tag> {
    let tag = await this.getTagbyName(name);
    if (tag === null) {
      tag = new Tag(name);
      await this.addTag(tag);
    }

    return tag;
  }

  async getAllViews(): Promise<View[]> {
    return (await this.viewRepository.find()) ?? [];
  }

  async getTaskById(id: string): Promise<Task | null> {
    return await this.taskRepository.findOneBy({ id });
  }

  async getViewById(id: string): Promise<View | null> {
    return await this.viewRepository.findOneBy({ id });
  }

  async updateTask(task: Task): Promise<void> {
    await this.scheduleTaskNotifications(task);
    await this.taskRepository.save(task);
  }

  async updateTasks(tasks: Task[]): Promise<void> {
    await this.taskRepository.save(tasks);
  }

  async updateView(view: View): Promise<void> {
    await this.viewRepository.save(view);
  }

  async updateViewSortBy(id: string, sortBy: SortBy): Promise<void> {
    const view = await this.viewRepository.findOneBy({ id });
    if (view !== null) {
      await this.viewRepository.save({ ...view, sortBy });
    }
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

  async erase(): Promise<void> {
    await this.taskRepository.clear();
    await this.tagRepository.clear();
    await this.viewRepository.clear();
  }
}

const SQLiteStorageLayerFactory = async (): Promise<SQLiteStorageLayer> => {
  const dataSource = new DataSource({
    database: "prioTasks",
    driver: require("expo-sqlite"),
    entities: [Task, Tag, View],
    synchronize: true,
    type: "expo",
  });
  await dataSource.initialize();
  return new SQLiteStorageLayer(dataSource);
};

export default SQLiteStorageLayerFactory;
