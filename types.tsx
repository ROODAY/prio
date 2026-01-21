/**
 * Learn more about using TypeScript with React Navigation:
 * https://reactnavigation.org/docs/typescript/
 */

import { BottomTabScreenProps } from "@react-navigation/bottom-tabs";
import { CompositeScreenProps } from "@react-navigation/native";
import { NativeStackScreenProps } from "@react-navigation/native-stack";
import Task from "./entities/Task";

declare global {
  namespace ReactNavigation {
    interface RootParamList extends RootStackParamList { }
  }
}

// export type DeletedTask = Omit<Task, "status" | "end" | "modified"> & {
//   status: "deleted";
//   end: Date;
//   modified: Date;
// };

// export type CompletedTask = Omit<Task, "status" | "end" | "modified"> & {
//   status: "completed";
//   end: Date;
//   modified: Date;
// };

// export type WaitingTask = Omit<Task, "status" | "wait"> & {
//   status: "waiting";
//   wait: Date;
// };

// export type RecurringParentTask = Omit<Task, "status" | "recur" | "due"> & {
//   status: "recurring";
//   recur: string;
//   due: Date;
// };

// export type RecurringChildTask = Task;

export type RootStackParamList = {
  "All Tasks": undefined;
  "Completed Tasks": {} | undefined;
  "Uncompleted Tasks": {} | undefined;
  "Custom View": { viewId: string; viewName: string; sortBy: SortBy };
  Modal: undefined;
  NotFound: undefined;
  "Add Task": undefined;
  "Add View": undefined;
  Settings: undefined;
  "View Task": { taskId: string };
  "Review Tasks": undefined;
  Main: { screen: string };
  Test: undefined;
};

export type RootStackScreenProps<Screen extends keyof RootStackParamList> =
  NativeStackScreenProps<RootStackParamList, Screen>;

export type RootTabParamList = {
  TabOne: undefined;
  TabTwo: undefined;
};

export type RootTabScreenProps<Screen extends keyof RootTabParamList> =
  CompositeScreenProps<
    BottomTabScreenProps<RootTabParamList, Screen>,
    NativeStackScreenProps<RootStackParamList>
  >;

export enum SortBy {
  DueDate = "dueDate",
  Name = "name",
  EntryDate = "entry",
  Custom = "custom"
};
