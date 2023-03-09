import { NativeStackScreenProps } from "@react-navigation/native-stack";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { FAB } from "@rneui/themed";
import Icon from "react-native-vector-icons/FontAwesome";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import TaskList from "../components/TaskList";

import { View } from "../components/Themed";
import { Tag, Task, View as TaskView } from "../entities";
import { RootStackParamList, SortBy } from "../types";
import TaskEntryBar from "../components/TaskEntryBar";
import { Predicate, tryParse } from "../predicates/Predicate";

type TaskListScreenProps = (
  | NativeStackScreenProps<RootStackParamList, "All Tasks">
  | NativeStackScreenProps<RootStackParamList, "Completed Tasks">
  | NativeStackScreenProps<RootStackParamList, "Uncompleted Tasks">
  | NativeStackScreenProps<RootStackParamList, "Custom View">
) & {
  predicate?: (task: Task, index: number, array: Task[]) => boolean;
};

type PredicateType = (task: Task, index: number, array: Task[]) => boolean;

const generatePredicateFromView =
  (view: TaskView): PredicateType =>
  (task: Task, index: number, array: Task[]) => {
    let shouldInclude = true;
    if (view.tags && view.tags.length > 0) {
      shouldInclude =
        shouldInclude &&
        view.tags.every((tag) =>
          task.tags.find((taskTag) => taskTag.id === tag.id)
        );
    }
    return shouldInclude;
  };

const TaskListScreen = React.memo(
  ({ navigation, predicate, route }: TaskListScreenProps) => {
    const [loading, setLoading] = useState(true);
    const [tasks, setTasks] = useState<Task[]>([]);
    const storageLayer = useContext(StorageLayerContext);
    const [defaultTags, setDefaultTags] = useState<Tag[]>([]);

    const sortTasks = (tasks: Task[], sortBy: SortBy): Task[] => {
      switch (sortBy) {
        case "dueDate":
          return tasks.sort((a, b) => (a.due > b.due ? 1 : -1));
        case "name":
          return tasks.sort((a, b) => (a.title > b.title ? 1 : -1));
        default:
          return tasks.sort();
      }
    };

    const loadTasks = async (showLoader?: boolean, sortBy?: SortBy) => {
      if (showLoader) setLoading(true);
      const tasks = await storageLayer?.getAllTasks();
      if (tasks !== undefined) {
        if (predicate) {
          setTasks(sortTasks(tasks.filter(predicate), sortBy ?? "name"));
        } else if (route.name === "Custom View" && route.params.viewId) {
          const view = await storageLayer!.getViewById(route.params.viewId);
          if (view) {
            const predicate: Predicate = tryParse(JSON.parse(view.predicate));
            setTasks(tasks.filter((task) => predicate.evaluate(task)));
          }
        } else {
          setTasks(tasks);
        }
      }
      if (showLoader) setLoading(false);
    };

    useEffect(() => {
      loadTasks(true);
      const unsubscribe = navigation.addListener("focus", async () => {
        let sortBy: SortBy = "name";
        if (route.name === "Custom View") {
          const view = await storageLayer?.getViewById(route.params.viewId);
          setDefaultTags(view?.tags ?? []);
          sortBy = route.params.sortBy;
        }
        loadTasks(false, sortBy);
      });
      return unsubscribe;
    }, [navigation, route]);

    return (
      <View style={styles.container}>
        <TaskList
          loading={loading}
          refreshTasks={loadTasks}
          tasks={tasks}
          setTasks={setTasks}
          viewTask={(taskId) => navigation.navigate("View Task", { taskId })}
        />
        {false && (
          <FAB
            onPress={() => navigation.navigate("Add Task")}
            placement="right"
            icon={<Icon name="plus" size={24} color="white" />}
          />
        )}
        <TaskEntryBar
          refreshParentTasks={loadTasks}
          defaultTags={defaultTags}
        />
      </View>
    );
  }
);

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  title: {
    fontSize: 20,
    fontWeight: "bold",
  },
  separator: {
    marginVertical: 30,
    height: 1,
    width: "80%",
  },
});

export default TaskListScreen;
