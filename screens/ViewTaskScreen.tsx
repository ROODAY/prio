import { NativeStackScreenProps } from "@react-navigation/native-stack";
import React, { useState, useContext, useEffect } from "react";
import { StyleSheet, Alert } from "react-native";
import { Button, Input } from "@rneui/themed";
import { StorageLayerContext } from "../api/storage/StorageLayer";

import { Text, View } from "../components/Themed";
import Task from "../entities/Task";
import { RootStackParamList } from "../types";
import { TaskFields } from "./NewTaskScreen";

const ViewTaskScreen = ({
  route,
  navigation,
}: NativeStackScreenProps<RootStackParamList, "View Task">) => {
  const [task, setTask] = useState<Task>({ ...new Task(), tags: [] });
  const storageLayer = useContext(StorageLayerContext);

  useEffect(() => {
    const loadTask = async () => {
      const { taskId } = route.params;
      if (taskId) {
        const task = await storageLayer?.getTaskById(taskId);
        if (task) {
          setTask(task);
        } else {
          navigation.goBack();
        }
      }
    };
    loadTask();
  }, [route, navigation]);

  const saveTask = async () => {
    if (task !== undefined) {
      await storageLayer?.updateTask(task);
      navigation.goBack();
    }
  };

  const deleteTask = async () => {
    if (task !== undefined) {
      Alert.alert("Are you sure?", "Deleting a task can't be undone!", [
        {
          text: "Cancel",
          style: "cancel",
        },
        {
          text: "Delete",
          onPress: async () => {
            await storageLayer?.deleteTaskById(task.id);
            navigation.goBack();
          },
        },
      ]);
    }
  };

  return (
    <View style={styles.container}>
      {task === undefined ? (
        <Text>Loading...</Text>
      ) : (
        <React.Fragment>
          <TaskFields task={task} setTask={setTask} />
          <View style={{ flexGrow: 1 }} />
          <View
            style={{ flexDirection: "row", justifyContent: "space-around" }}
          >
            <Button onPress={deleteTask} title="Delete" />
            <Button onPress={saveTask} title="Save" />
          </View>
        </React.Fragment>
      )}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flexGrow: 1,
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

export default ViewTaskScreen;
