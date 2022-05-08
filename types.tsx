/**
 * Learn more about using TypeScript with React Navigation:
 * https://reactnavigation.org/docs/typescript/
 */

import { BottomTabScreenProps } from '@react-navigation/bottom-tabs';
import { CompositeScreenProps } from '@react-navigation/native';
import { NativeStackScreenProps } from '@react-navigation/native-stack';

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

export type Task = {
  status: Status;
  uuid: UUID;
  id: UUID; // for diff sync
  owner: UUID;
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
