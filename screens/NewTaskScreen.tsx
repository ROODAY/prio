import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useContext, useEffect, useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';
import AsyncStorage from '@react-native-async-storage/async-storage';

import { Text, View } from '../components/Themed';
import { RootStackParamList } from '../types';
import Task from '../entities/Task';
import { StorageLayerContext } from '../api/storage/StorageLayer';
import { StyledDateTimePicker } from '../components/StyledDateTimePicker';

const NewTaskScreen = ({ navigation }: NativeStackScreenProps<RootStackParamList>) => {
  const [task, setTask] = useState<Task>(new Task("me"));
  const storageLayer = useContext(StorageLayerContext);

  const uploadTask = async () => {
    await storageLayer?.addTask(task);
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
      <StyledDateTimePicker />
      <Button onPress={uploadTask} title="Add" />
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
