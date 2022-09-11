import { NativeStackScreenProps } from "@react-navigation/native-stack";
import { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { Button } from "@rneui/themed";
import AutocompleteTags from "react-native-autocomplete-tags";

import { View, Input } from "../components/Themed";
import { RootStackParamList } from "../types";
import { Task, Tag } from "../entities";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { StyledDateTimePicker } from "../components/StyledDateTimePicker";
import * as Notifications from "expo-notifications";

const NewTaskScreen = ({
  navigation,
}: NativeStackScreenProps<RootStackParamList>) => {
  const [task, setTask] = useState<Task>(new Task("me"));
  const storageLayer = useContext(StorageLayerContext);
  const [tags, setTags] = useState<Tag[]>([]);

  useEffect(() => {
    const loadTags = async () => {
      const tags = await storageLayer!.getAllTags();
      setTags(tags);
    };

    loadTags();
    if (task.tags === undefined) setTask({ ...task, tags: [] });
  }, []);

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
      <AutocompleteTags
        tags={task.tags}
        suggestions={tags}
        onChangeTags={(tags) => setTask({ ...task, tags })}
        onAddNewTag={(input: string) => {
          const newTag = new Tag(input);
          const tags = [...task.tags, newTag];
          setTask({ ...task, tags });
        }}
        suggestionExtractor={(tag: Tag) => tag.name}
        labelExtractor={(tag: Tag) => tag.name}
      />
      <Button disabled={!task.title} onPress={uploadTask} title="Add" />
    </View>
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
