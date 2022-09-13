import { NativeStackScreenProps } from "@react-navigation/native-stack";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { Button } from "@rneui/themed";
import AutocompleteTags from "react-native-autocomplete-tags";
import { Dropdown } from "react-native-element-dropdown";

import { View, Input, useThemeColor, Text } from "../components/Themed";
import { RootStackParamList } from "../types";
import { Task, Tag } from "../entities";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { StyledDateTimePicker } from "../components/StyledDateTimePicker";
import * as Notifications from "expo-notifications";

const NewTaskScreen = ({
  navigation,
}: NativeStackScreenProps<RootStackParamList>) => {
  const [task, setTask] = useState<Task>({ ...new Task("me"), tags: [] });
  const storageLayer = useContext(StorageLayerContext);

  const uploadTask = async () => {
    if (task.due) {
      const schedulingOptions = {
        content: {
          title: task.title,
          body: task.description,
          sound: true,
          priority: Notifications.AndroidNotificationPriority.HIGH,
          color: "blue",
          data: {
            taskId: task.id,
          },
        },
        trigger: {
          date: task.due,
        },
      };
      task.dueNotificationId = await Notifications.scheduleNotificationAsync(
        schedulingOptions
      );
    }
    await storageLayer?.addTask(task);
    setTask({ ...new Task("me"), tags: [] });
    navigation.goBack();
  };

  if (task.tags === undefined) return null;

  return (
    <View style={styles.container}>
      <TaskFields task={task} setTask={setTask} />
      <View style={{ flexGrow: 1 }} />
      <Button disabled={!task.title} onPress={uploadTask} title="Add" />
    </View>
  );
};

type TaskFieldsProps = {
  task: Task;
  setTask: React.Dispatch<React.SetStateAction<Task>>;
};

export const TaskFields: React.FC<TaskFieldsProps> = ({ task, setTask }) => {
  const storageLayer = useContext(StorageLayerContext);
  const [tags, setTags] = useState<Tag[]>([]);
  const textColor = useThemeColor({}, "text");

  useEffect(() => {
    const loadTags = async () => {
      const tags = await storageLayer!.getAllTags();
      setTags(tags);
    };

    loadTags();
  }, []);

  return (
    <React.Fragment>
      <Input
        placeholder="Title"
        value={task.title}
        onChangeText={(title) => setTask({ ...task, title })}
      />
      <Input
        placeholder="Description"
        value={task.description}
        onChangeText={(description) => setTask({ ...task, description })}
      />
      <StyledDateTimePicker
        date={task.due}
        setDate={(newDate) => {
          setTask({ ...task, due: newDate });
        }}
      />
      <Dropdown
        placeholder="Priority"
        placeholderStyle={{ color: textColor }}
        selectedTextStyle={{ color: textColor }}
        data={[
          { label: "High", value: "H" },
          { label: "Medium", value: "M" },
          { label: "Low", value: "L" },
        ]}
        labelField="label"
        valueField="value"
        onChange={(item) => setTask({ ...task, priority: item.value })}
        value={task.priority}
      />
      <AutocompleteTags
        tags={task.tags}
        inputProps={{
          placeholder: "Add a tag...",
          placeholderTextColor: textColor,
        }}
        suggestions={tags}
        onChangeTags={(tags) => setTask({ ...task, tags })}
        onAddNewTag={(input: string) => {
          const newTag = new Tag(input);
          const tags = [...task.tags, newTag];
          setTask({ ...task, tags });
        }}
        suggestionExtractor={(tag: Tag) => tag.name}
        labelExtractor={(tag: Tag) => tag.name}
        containerStyle={{ borderWidth: 2, borderColor: "gray" }}
      />
    </React.Fragment>
  );
};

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

export default NewTaskScreen;
