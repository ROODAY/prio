import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useContext, useEffect, useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';
import AsyncStorage from '@react-native-async-storage/async-storage';
import 'react-native-get-random-values';
import { v4 as uuidv4 } from 'uuid';

import EditScreenInfo from '../components/EditScreenInfo';
import { Text, View } from '../components/Themed';
import Config from '../constants/Config';
import { RootStackParamList, Task } from '../types';
import { SyncApiServiceContext, TasksContext } from '../api/SyncApiService';

const emptyTask: Task = {
  status: 'pending',
  owner: '',
  entry: new Date(),
  title: '',
  id: ''
}

const NewTaskScreen = ({ navigation }: NativeStackScreenProps<RootStackParamList>) => {
  const [taskData, setTaskData] = useState<Task>(emptyTask);
  const [userId, setUserId] = useState("");
  const syncApiService = useContext(SyncApiServiceContext);
  const { setTasks } = useContext(TasksContext);

  useEffect(() => {
    const loadUserId = async () => {
      try {
        const userId = await AsyncStorage.getItem('userId')
        if (userId !== null) {
          setUserId(userId);
        }
      } catch (e) {
        console.error(e);
      }
    }
    loadUserId();
  }, []);

  const uploadTask = async () => {
    const something = syncApiService.createTask({ ...taskData, owner: userId, id: uuidv4() });
    //console.log("returned from create", something)
    // await fetch(`${Config.API_BASE_URL}/tasks/add`, {
    //   method: "POST",
    //   mode: "cors",
    //   headers: {
    //     "Content-Type": "application/json"
    //   },
    //   body: JSON.stringify({ ...taskData, owner: userId }),
    // }).catch(err => alert(err));
    //const newTasks = await syncApiService.client.sync();
    // //console.log("created a task", newTasks)
    // setTasks(newTasks);
    navigation.goBack();
  }

  return (
    <View style={styles.container}>
      <Input
        placeholder='Title'
        value={taskData.title}
        onChangeText={(title) => setTaskData({ ...taskData, title })}
      />
      <Input
        placeholder='Description'
        value={taskData.description}
        onChangeText={(description) => setTaskData({ ...taskData, description })}
      />
      <Button onPress={uploadTask} title="save" />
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
