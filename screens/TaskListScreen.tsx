import AsyncStorage from "@react-native-async-storage/async-storage";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet, ScrollView, RefreshControl } from 'react-native';
import { ListItem, FAB } from "react-native-elements";
import Icon from 'react-native-vector-icons/FontAwesome';
import { Collection, CollectionChangeSet } from "realm";
import RealmContext from "../components/RealmContext";

import { Text, View } from '../components/Themed';
import { Task, RootTabScreenProps } from '../types';

const TabOneScreen = ({ navigation }: RootTabScreenProps<'TabOne'>) => {
  const [loading, setLoading] = useState<boolean>(false);
  const [userId, setUserId] = useState("");
  const [realm, setRealm] = useState<Realm | null>(null);
  const [tasks, setTasks] = useState<Collection<Task> | undefined>(undefined);

  const realmApp = useContext(RealmContext);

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
    if (realm) {
      const tasks = realm.objects<Task>("Task");
      const listener = (tasks: Collection<Task>, _changes: CollectionChangeSet) => {
        setTasks(tasks);
      }
      tasks.addListener(listener);
      setTasks(tasks);
    }

    return () => {
      if (realm) {
        realm.removeAllListeners();
      }
    }
  }, [realm])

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
  // onPress={() => navigation.navigate("ViewTask", { task })}
  return (
    <ScrollView contentContainerStyle={styles.container} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => {
      {
        if (realm) {
          setTasks(realm.objects<Task>("Task"))
        }
      }
    }
    } />}>
      <Text style={styles.title}>Tasks</Text>
      {(loading || tasks === undefined) ? <Text>Loading...</Text> : (
        <View>
          {
            tasks.map((task, i) => (
              <ListItem key={i} bottomDivider >
                <ListItem.Content>
                  <ListItem.Title>{task.title}</ListItem.Title>
                  <ListItem.Subtitle>{task.status}</ListItem.Subtitle>
                  <ListItem.Subtitle>{task.description}</ListItem.Subtitle>
                </ListItem.Content>
              </ListItem>
            ))
          }
        </View>
      )}
      <FAB onPress={() => navigation.navigate("AddTask")} placement="right" icon={
        <Icon name="plus" size={24} color="white" />
      } />
    </ScrollView>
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

export default TabOneScreen;
