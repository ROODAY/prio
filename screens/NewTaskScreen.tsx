import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { useContext, useState } from 'react';
import { StyleSheet } from 'react-native';
import { Button } from 'react-native-elements';

import { View, Input } from '../components/Themed';
import { RootStackParamList } from '../types';
import Task from '../entities/Task';
import { StorageLayerContext } from '../api/storage/StorageLayer';
import { StyledDateTimePicker } from '../components/StyledDateTimePicker';
import * as Notifications from 'expo-notifications';

const NewTaskScreen = ({ navigation }: NativeStackScreenProps<RootStackParamList>) => {
  const [task, setTask] = useState<Task>(new Task("me"));
  const storageLayer = useContext(StorageLayerContext);

  const uploadTask = async () => {
    if (task.due) {
      const schedulingOptions = {
        content: {
          title: task.title,
          body: task.description,
          sound: true,
          priority: Notifications.AndroidNotificationPriority.HIGH,
          color: 'blue',
          data: {
            taskId: task.id
          }
        },
        trigger: {
          date: task.due
        },
      };
      task.dueNotificationId = await Notifications.scheduleNotificationAsync(schedulingOptions);
    }
    await storageLayer?.addTask(task);
    setTask(new Task("me"));
    navigation.goBack();
  }

  return (
    <View style={styles.container}>
      <Input
        placeholder='Title'
        value={task.title}
        onChangeText={(title) => setTask({ ...task, title })}
      />
      <Input
        placeholder='Description'
        value={task.description}
        onChangeText={(description) => setTask({ ...task, description })}
      />
      <StyledDateTimePicker date={task.due} setDate={(newDate) => { setTask({ ...task, due: newDate }) }} />
      <Button disabled={!task.title} onPress={uploadTask} title="Add" />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
  title: {
    fontSize: 20,
    fontWeight: 'bold',
  },
  separator: {
    marginVertical: 30,
    height: 1,
    width: '80%',
  },
});

export default NewTaskScreen;
