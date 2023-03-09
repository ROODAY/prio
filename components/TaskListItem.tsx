import React, { useState, useContext, Fragment, useEffect } from "react";
import { Button, CheckBox, Icon, ListItem } from "@rneui/themed";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import Task, { Status } from "../entities/Task";
import navigation from "../navigation";
import { View } from "./Themed";
import { COMPLETED_TAG_NAME } from "../constants/Strings";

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

  const updateTask = async (task: Task) => {
    await storageLayer?.updateTask(task);
    setTask(task);
    refreshParentTasks();
  };

  return (
    <ListItem bottomDivider onPress={taskOnPress}>
      <ListItem.Content
        style={{
          flexDirection: "row",
          backgroundColor:
            task.status == "completed" ? "lightgrey" : "transparent",
          color: "red",
          alignItems: "center",
        }}
      >
        <Button
          buttonStyle={{
            backgroundColor: task.tags.some((t) => t.name === "My Day")
              ? "blue"
              : "transparent",
          }}
        >
          <Icon
            name="checklist"
            type="octicon"
            color={
              task.tags.some((t) => t.name === "My Day") ? "white" : "gray"
            }
            backgroundColor="transparent"
            onPress={async () => {
              const myDayTag = await storageLayer?.getTagbyName("My Day");
              if (!myDayTag) return;
              if (task.tags.some((t) => t.id === myDayTag?.id)) {
                updateTask({
                  ...task,
                  tags: task.tags.filter((t) => t.id !== myDayTag?.id),
                });
              } else {
                updateTask({ ...task, tags: [...task.tags, myDayTag] });
              }
            }}
          />
        </Button>
        <View
          style={{ flex: 1, backgroundColor: "transparent", marginLeft: 10 }}
        >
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
          checked={task.tags.some((t) => t.name === COMPLETED_TAG_NAME)}
          onPress={async () => {
            const completedTag = await storageLayer?.getTagbyName(
              COMPLETED_TAG_NAME
            );
            if (!completedTag) return;
            if (task.tags.some((t) => t.id === completedTag?.id)) {
              updateTask({
                ...task,
                tags: task.tags.filter((t) => t.id !== completedTag?.id),
              });
            } else {
              updateTask({ ...task, tags: [...task.tags, completedTag] });
            }
          }}
        ></CheckBox>
      </ListItem.Content>
    </ListItem>
  );
};

export default TaskListItem;
