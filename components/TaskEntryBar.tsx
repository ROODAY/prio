import React, {
  SetStateAction,
  useContext,
  useEffect,
  useRef,
  useState,
} from "react";
import { Tag, Task } from "../entities";
import { TaskFields } from "../screens/NewTaskScreen";
import { useThemeColor, View } from "../components/Themed";
import { Animated } from "react-native";
import { Button, Input, Icon } from "@rneui/themed";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import navigation from "../navigation";

type TaskEntryBarProps = {
  refreshParentTasks: Function;
  defaultTags?: Tag[];
};

const TaskEntryBar: React.FC<TaskEntryBarProps> = ({
  refreshParentTasks,
  defaultTags,
}) => {
  const [task, setTask] = useState<Task>({
    ...new Task("me"),
    tags: defaultTags ?? [],
  });
  const [collapsed, setCollapsed] = useState(true);
  const storageLayer = useContext(StorageLayerContext);

  const textColor = useThemeColor({}, "text");

  const saveTask = async () => {
    await storageLayer!.addTask(task);
    setTask({ ...new Task("me"), tags: defaultTags ?? [] });
    refreshParentTasks();
  };

  useEffect(() => {
    setTask({ ...new Task("me"), tags: defaultTags ?? [] });
  }, [defaultTags]);

  return (
    <View style={{ borderWidth: 2, borderColor: "gray" }}>
      {collapsed ? (
        <View style={{ flexDirection: "row" }}>
          <Button style={{ flex: 1 }} onPress={() => setCollapsed(false)}>
            <Icon name="expand-less" color="white" />
          </Button>
          <Input
            placeholder="Title"
            value={task.title}
            onChangeText={(title) => setTask({ ...task, title })}
            containerStyle={{ flex: 1 }}
            inputStyle={{ color: textColor }}
          />
          <Button
            style={{ flex: 1 }}
            onPress={saveTask}
            disabled={task.title === "" || task.title === undefined}
          >
            <Icon name="add" color="white" />
          </Button>
        </View>
      ) : (
        <React.Fragment>
          <TaskFields task={task} setTask={setTask} />
          <View
            style={{ flexDirection: "row", justifyContent: "space-around" }}
          >
            <Button style={{ flexGrow: 1 }} onPress={() => setCollapsed(true)}>
              <Icon name="expand-more" color="white" />
            </Button>
            <Button
              style={{ flexGrow: 1 }}
              onPress={saveTask}
              disabled={task.title === "" || task.title === undefined}
            >
              <Icon name="add" color="white" /> Save
            </Button>
          </View>
        </React.Fragment>
      )}
    </View>
  );
};

export default TaskEntryBar;
