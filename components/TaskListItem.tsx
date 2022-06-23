import React, { useState, useContext } from "react";
import { CheckBox, ListItem } from "react-native-elements";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import Task, { Status } from "../entities/Task";
import navigation from "../navigation";

type TaskListItemProps = {
  task: Task;
  taskOnPress: any;

}

const TaskListItem: React.FC<TaskListItemProps> = ({ task: initialTask, taskOnPress }) => {
  const [task, setTask] = useState<Task>(initialTask);
  const storageLayer = useContext(StorageLayerContext);

  return (
    <ListItem bottomDivider onPress={taskOnPress}>
      <ListItem.Content>
        <ListItem.Title>{task.title}</ListItem.Title>
        <ListItem.Subtitle>{task.description}</ListItem.Subtitle>
        <CheckBox
          checked={task.status == "completed"}
          onPress={async () => {
            const status: Status = task.status == "completed" ? "pending" : "completed";
            await storageLayer?.updateTask({ ...task, status }); // this must be called *before* setTask, due to race conditions
            setTask({ ...task, status });
          }}>
        </CheckBox>
      </ListItem.Content>
    </ListItem>
  );
}

export default TaskListItem;
