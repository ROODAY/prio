import { NativeStackScreenProps } from '@react-navigation/native-stack';
import React, { useState, useContext, useEffect } from 'react';
import { StyleSheet, Alert } from 'react-native';
import { Button, Input } from 'react-native-elements';
import { StorageLayerContext } from '../api/storage/StorageLayer';

import { Text, View } from '../components/Themed';
import Task from '../entities/Task';
import { RootStackParamList } from '../types';

const ViewTaskScreen = ({ route, navigation }: NativeStackScreenProps<RootStackParamList, "View Task">) => {
  const [task, setTask] = useState<Task | undefined>(undefined);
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
    }
    loadTask();
  }, [route, navigation]);

  const saveTask = async () => {
    if (task !== undefined) {
      await storageLayer?.updateTask(task);
      navigation.goBack();
    }
  }

  const deleteTask = async () => {
    if (task !== undefined) {
      Alert.alert(
        "Are you sure?",
        "Deleting a task can't be undone!",
        [
          {
            text: "Cancel",
            style: "cancel"
          },
          {
            text: "Delete", onPress: async () => {
              await storageLayer?.deleteTaskById(task.id);
              navigation.goBack();
            }
          }
        ]
      );
    }
  }

  return (
    <View style={styles.container}>
      {task === undefined ? <Text>Loading...</Text> : (
        <View>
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
          <Button onPress={saveTask} title="Save" />
          <Button onPress={deleteTask} title="Delete" />
        </View>
      )
      }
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

export default ViewTaskScreen;
