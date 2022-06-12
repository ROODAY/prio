/**
 * Learn more about using TypeScript with React Navigation:
 * https://reactnavigation.org/docs/typescript/
 */

import { BottomTabScreenProps } from '@react-navigation/bottom-tabs';
import { CompositeScreenProps } from '@react-navigation/native';
import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { ObjectId } from 'bson';
import Realm from "realm";

declare global {
  namespace ReactNavigation {
    interface RootParamList extends RootStackParamList { }
  }
}

export type UUID = string;

export type Status = "pending"
  | "deleted"
  | "completed"
  | "waiting"
  | "recurring";

export class Task {
  _id: ObjectId;
  status: Status;
  owner: string;
  entry: Date;
  title: string;
  start?: Date;
  end?: Date;
  due?: Date;
  until?: Date;
  wait?: Date;
  modified?: Date;
  scheduled?: Date;
  recur?: string;
  mask?: string;
  imask?: number;
  parent?: UUID;
  project?: string;
  priority?: string;
  depends?: UUID[];
  tags?: string[];
  description?: string;
  UDA?: object;

  constructor(
    title: string,
    owner: string,
    status: Status = "pending",
    id = new ObjectId(),
  ) {
    this._id = id;
    this.status = status;
    this.owner = owner;
    this.entry = new Date();
    this.title = title;
  }

  static schema = {
    name: 'Task',
    primaryKey: '_id',
    properties: {
      _id: 'objectId',
      status: 'string',
      owner: 'string',
      entry: 'date',
      title: 'string',
      start: 'date?',
      end: 'date?',
      due: 'date?',
      until: 'date?',
      wait: 'date?',
      modified: 'date?',
      scheduled: 'date?',
      recur: 'string?',
      mask: 'string?',
      imask: 'int?',
      parent: 'objectId?',
      project: 'string?',
      priority: 'string?',
      // depends: "objectId[]?",
      // tags: "string[]?",
      description: 'string?',
      UDA: 'string?',
      test: "string?"
    }
  };
}

export type DeletedTask = Omit<Task, "status" | "end" | "modified"> & {
  status: "deleted";
  end: Date;
  modified: Date;
};

export type CompletedTask = Omit<Task, "status" | "end" | "modified"> & {
  status: "completed";
  end: Date;
  modified: Date;
};

export type WaitingTask = Omit<Task, "status" | "wait"> & {
  status: "waiting";
  wait: Date;
};

export type RecurringParentTask = Omit<Task, "status" | "recur" | "due"> & {
  status: "recurring";
  recur: string;
  due: Date;
};

export type RecurringChildTask = Task;

export type RootStackParamList = {
  TaskList: undefined;
  Modal: undefined;
  NotFound: undefined;
  AddTask: undefined;
  Settings: undefined;
  ViewTask: { task: Task };
};

export type RootStackScreenProps<Screen extends keyof RootStackParamList> = NativeStackScreenProps<
  RootStackParamList,
  Screen
>;

export type RootTabParamList = {
  TabOne: undefined;
  TabTwo: undefined;
};

export type RootTabScreenProps<Screen extends keyof RootTabParamList> = CompositeScreenProps<
  BottomTabScreenProps<RootTabParamList, Screen>,
  NativeStackScreenProps<RootStackParamList>
>;
