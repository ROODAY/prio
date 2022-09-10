import { NativeStackScreenProps } from "@react-navigation/native-stack";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { FAB } from "@rneui/themed";
import Icon from "react-native-vector-icons/FontAwesome";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import TaskList from "../components/TaskList";

import { View } from "../components/Themed";
import Task from "../entities/Task";
import { RootStackParamList } from "../types";

type TaskListScreenProps = (
  | NativeStackScreenProps<RootStackParamList, "TaskList">
  | NativeStackScreenProps<RootStackParamList, "Completed Tasks">
  | NativeStackScreenProps<RootStackParamList, "Uncompleted Tasks">
  | NativeStackScreenProps<RootStackParamList, "Custom View">
) & {
  predicate?: (task: Task, index: number, array: Task[]) => boolean;
};

const TaskListScreen = React.memo(
  ({ navigation, predicate }: TaskListScreenProps) => {
    const [loading, setLoading] = useState(true);
    const [tasks, setTasks] = useState<Task[]>([]);
    const storageLayer = useContext(StorageLayerContext);

    const loadTasks = async () => {
      setLoading(true);
      const tasks = await storageLayer?.getAllTasks();
      if (tasks !== undefined) {
        setTasks(predicate ? tasks.filter(predicate) : tasks);
      }
      setLoading(false);
    };

    useEffect(() => {
      loadTasks();
      const unsubscribe = navigation.addListener("focus", loadTasks);
      return unsubscribe;
    }, [navigation]);

    return (
      <View style={styles.container}>
        <TaskList
          loading={loading}
          resfreshTasks={loadTasks}
          tasks={tasks}
          viewTask={(taskId) => navigation.navigate("View Task", { taskId })}
        />
        <FAB
          onPress={() => navigation.navigate("Add Task")}
          placement="right"
          icon={<Icon name="plus" size={24} color="white" />}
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
