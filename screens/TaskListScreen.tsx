import { NativeStackScreenProps } from "@react-navigation/native-stack";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { FAB } from "@rneui/themed";
import Icon from "react-native-vector-icons/FontAwesome";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import TaskList from "../components/TaskList";

import { View } from "../components/Themed";
import { Tag, Task } from "../entities";
import { RootStackParamList, SortBy } from "../types";
import TaskEntryBar from "../components/TaskEntryBar";
import { Predicate, tryParse } from "../predicates/Predicate";

type OrderMap = {
  [key: string]: number;
}

const TaskListScreen = React.memo(
  ({ navigation, route }: NativeStackScreenProps<RootStackParamList, "Custom View">) => {
    const [loading, setLoading] = useState(false);
    const [tasks, setTasks] = useState<Task[]>([]);
    const storageLayer = useContext(StorageLayerContext);
    const [defaultTags, setDefaultTags] = useState<Tag[]>([]);

    const sortTasks = <E extends SortBy>(tasks: Task[], sortBy: SortBy, orderMap: OrderMap): Task[] => {
      switch (sortBy) {
        case "dueDate":
          return tasks.sort((a, b) => (a.due > b.due ? 1 : -1));
        case "name":
          return tasks.sort((a, b) => (a.title > b.title ? 1 : -1));
        case "entry":
          return tasks.sort((a, b) => (a.entry < b.entry ? 1 : -1));
        case "custom":
          return tasks.sort((a, b) => (orderMap[a.id] - orderMap[b.id]))
        default:
          return tasks.sort();
      }
    };

    const loadTasks = async (showLoader?: boolean, sortBy?: SortBy) => {
      if (showLoader) setLoading(true);
      if (storageLayer === undefined) return;

      const tasks = await storageLayer.getAllTasks();
      const view = await storageLayer.getViewById(route.params.viewId);
      if (view === null) return;

      console.log(view)

      setDefaultTags(view.tags)
      const predicate: Predicate = tryParse(JSON.parse(view.predicate));
      let orderMap = {};
      if (view.customSortOrder) {
        orderMap = JSON.parse(view.customSortOrder) as OrderMap;
      }

      setTasks(sortTasks(tasks.filter((task) => predicate.evaluate(task)), route.params.sortBy, orderMap));

      if (showLoader) setLoading(false);
    };

    useEffect(() => {
      loadTasks(false, route.params.sortBy);
    }, [navigation, route]);

    const reorderTasks = async (tasks: Task[]) => {
      setTasks(tasks)

      if (storageLayer === undefined) throw "Storage layer undefined";


      let customSortOrder: OrderMap = {};
      customSortOrder = tasks.reduce((orderMap, task, index) => {
        orderMap[task.id] = index;
        return orderMap;
      }, customSortOrder);

      const view = await storageLayer.getViewById(route.params.viewId);
      if (view === null) throw "View is null!";
      view.customSortOrder = JSON.stringify(customSortOrder);
      console.log(view.customSortOrder);
      storageLayer.updateView(view);
    }

    return (
      <View style={styles.container}>
        <TaskList
          loading={loading}
          refreshTasks={loadTasks}
          tasks={tasks}
          setTasks={reorderTasks}
          viewTask={(taskId) => navigation.navigate("View Task", { taskId })}
        />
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
