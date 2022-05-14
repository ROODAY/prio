import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useContext, useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';
import { SyncApiServiceContext } from '../api/SyncApiService';

import EditScreenInfo from '../components/EditScreenInfo';
import { Text, View } from '../components/Themed';
import Config from '../constants/Config';
import { RootStackParamList } from '../types';

const ViewTaskScreen = ({ route, navigation }: NativeStackScreenProps<RootStackParamList, "ViewTask">) => {
  const { task } = route.params;
  const syncApiService = useContext(SyncApiServiceContext);

  const deleteTask = async () => {
    syncApiService.deleteTaskById(task.id);
    // await fetch(`${Config.API_BASE_URL}/tasks/${task.uuid}`, {
    //   method: "DELETE",
    //   mode: "cors",
    // }).catch(err => alert(err));
    //const newTasks = await syncApiService.client.sync();
    // console.log("deleted a task", newTasks)
    navigation.goBack();
  }

  return (
    <View style={styles.container}>
      <Text>Title: {task.title}</Text>
      <Text>Description: {task.description}</Text>
      <Button onPress={deleteTask} title="Delete" />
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
