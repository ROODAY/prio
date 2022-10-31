import { Input } from "@rneui/base";
import React, { useContext, useEffect, useState } from "react";
import { Button } from "react-native";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { Task } from "../entities";
import { Text, useThemeColor, View } from "../components/Themed";
import cloneDeep from "lodash.clonedeep";
import Colors from "../constants/Colors";
import { TaskFields } from "./NewTaskScreen";
import { NativeStackScreenProps } from "@react-navigation/native-stack";
import { RootStackParamList } from "../types";

const ReviewTaskScreen = ({
  navigation,
}: NativeStackScreenProps<RootStackParamList, "Review Tasks">) => {
  const storageLayer = useContext(StorageLayerContext);
  const [tasks, setTasks] = useState<Task[]>([]);
  const [currentTaskIndex, setCurrentTaskIndex] = useState(0);
  const [currentTask, setCurrentTask] = useState<Task>({
    ...new Task(),
    tags: [],
  });
  const textColor = useThemeColor({}, "text");

  useEffect(() => {
    const loadTasks = async () => {
      const tasks = (await storageLayer!.getAllTasks())
        .filter(
          (task) => task.status !== "completed" && task.status !== "deleted"
        )
        .sort((a, b) => (a.entry > b.entry ? 1 : -1));
      if (tasks.length > 0) {
        setTasks(tasks);
        setCurrentTask(tasks[0]);
      }
    };

    loadTasks();
    const unsubscribe = navigation.addListener("focus", loadTasks);
    return unsubscribe;
  }, []);

  const changeTask = async (index: number) => {
    await storageLayer!.updateTask(currentTask);

    const newTasks = [
      ...tasks.slice(0, currentTaskIndex),
      cloneDeep(currentTask),
      ...tasks.slice(currentTaskIndex + 1),
    ];
    setTasks(newTasks);
    setCurrentTaskIndex(index);
    setCurrentTask(tasks[index]);
  };

  const deleteTask = () => { };

  return (
    <View style={{ flexGrow: 1 }}>
      {tasks.length > 0 ? (
        <React.Fragment>
          <TaskFields task={currentTask} setTask={setCurrentTask} />
          <View style={{ flexGrow: 1 }} />
          <View
            style={{ flexDirection: "row", justifyContent: "space-around" }}
          >
            <Button
              onPress={() => changeTask(currentTaskIndex - 1)}
              title="Prev"
              disabled={currentTaskIndex === 0}
            />
            <Button onPress={deleteTask} title="Delete" />
            {currentTaskIndex === tasks.length - 1 ? (
              <Button
                onPress={async () => {
                  await changeTask(currentTaskIndex);
                  navigation.pop();
                }}
                title="Done"
                disabled={currentTaskIndex !== tasks.length - 1}
              />
            ) : (
              <Button
                onPress={() => changeTask(currentTaskIndex + 1)}
                title="Next"
                disabled={currentTaskIndex === tasks.length - 1}
              />
            )}

          </View>
        </React.Fragment>
      ) : (
        <Text>No uncompleted tasks to review!</Text>
      )}
    </View>
  );
};

export default ReviewTaskScreen;
