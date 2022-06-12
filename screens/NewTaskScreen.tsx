import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useContext, useEffect, useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';
import AsyncStorage from '@react-native-async-storage/async-storage';
import 'react-native-get-random-values';
import { v4 as uuidv4 } from 'uuid';
import { ObjectId } from 'bson';

import { Text, View } from '../components/Themed';
import { Task, RootStackParamList } from '../types';
import RealmContext from '../components/RealmContext';

const NewTaskScreen = ({ navigation }: NativeStackScreenProps<RootStackParamList>) => {
  const realmApp = useContext(RealmContext);
  const [taskData, setTaskData] = useState<Task>(new Task('', realmApp.currentUser?.id || ""));
  const [userId, setUserId] = useState("");
  const [realm, setRealm] = useState<Realm | null>(null);


  useEffect(() => {
    const openRealm = async () => {
      try {
        const config = {
          schema: [Task.schema],
          sync: {
            user: realmApp.currentUser,
            partitionValue: realmApp.currentUser?.id,
          },
        };
        // @ts-ignore
        setRealm(new Realm(config));
      } catch (error) {
        throw `Error opening realm: ${JSON.stringify(error, null, 2)}`;
      }
    }
    openRealm();
  }, []);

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
    if (realm) {
      realm.write(() => {
        realm.create("Task", taskData);
      });
      navigation.goBack();
    } else {
      console.error("wait for the realm to open!")
    }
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
