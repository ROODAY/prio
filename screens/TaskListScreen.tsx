import AsyncStorage from "@react-native-async-storage/async-storage";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet, ScrollView, RefreshControl } from 'react-native';
import { ListItem, FAB } from "react-native-elements";
import Icon from 'react-native-vector-icons/FontAwesome';
import { Collection, CollectionChangeSet } from "realm";
import { RealmContext } from "../components/realm";

import { Text, View } from '../components/Themed';
import { Task, RootTabScreenProps } from '../types';

const TabOneScreen = ({ navigation }: RootTabScreenProps<'TabOne'>) => {
  const [loading, setLoading] = useState(false);
  const [tasks, setTasks] = useState<Collection<Task> | undefined>(undefined);
  const realm = useContext(RealmContext);

  useEffect(() => {
    if (realm) {
      const tasks = realm.objects<Task>("Task");
      const listener = (tasks: Collection<Task>, _changes: CollectionChangeSet) => {
        setTasks(tasks);
      }
      tasks.addListener(listener);
      setTasks(tasks);
    }
  }, [realm])

  // onPress={() => navigation.navigate("ViewTask", { task })}
  return (
    <ScrollView contentContainerStyle={styles.container} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => {
      {
        if (realm) {
          setLoading(true)
          setTasks(realm.objects<Task>("Task"))
          setLoading(false)
        }
      }
    }
    } />}>
      <Text style={styles.title}>Tasks</Text>
      {(tasks === undefined) ? <Text>Loading...</Text> : (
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
