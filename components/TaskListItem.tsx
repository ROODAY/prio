import React, { useState, useContext, Fragment, useEffect } from "react";
import { CheckBox, ListItem } from "@rneui/themed";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import Task, { Status } from "../entities/Task";
import navigation from "../navigation";
import { View } from "./Themed";

type TaskListItemProps = {
  task: Task;
  taskOnPress: () => void;
  refreshParentTasks: Function;
};

const TaskListItem: React.FC<TaskListItemProps> = ({
  task: initialTask,
  taskOnPress,
  refreshParentTasks,
}) => {
  const [task, setTask] = useState<Task>(initialTask);
  const storageLayer = useContext(StorageLayerContext);

  useEffect(() => {
    setTask(initialTask);
  }, [initialTask]);

  return (
    <ListItem bottomDivider onPress={taskOnPress}>
      <ListItem.Content
        style={{
          flexDirection: "row",
          backgroundColor:
            task.status == "completed" ? "lightgrey" : "transparent",
          color: "red",
        }}
      >
        <View style={{ flex: 1, backgroundColor: "transparent" }}>
          <ListItem.Title
            style={{ color: task.status == "completed" ? "grey" : "black" }}
          >
            {task.title}
          </ListItem.Title>
          <ListItem.Subtitle
            style={{ color: task.status == "completed" ? "grey" : "black" }}
          >
            {task.description}
          </ListItem.Subtitle>
        </View>
        <CheckBox
          checked={task.status == "completed"}
          onPress={async () => {
            const status: Status =
              task.status == "completed" ? "pending" : "completed";
            await storageLayer?.updateTask({ ...task, status }); // this must be called *before* setTask, due to race conditions
            setTask({ ...task, status });
            refreshParentTasks();
          }}
        ></CheckBox>
      </ListItem.Content>
    </ListItem>
  );
};

export default TaskListItem;
