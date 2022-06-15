import React, { useContext, useEffect, useState } from "react";
import { StyleSheet, ScrollView, RefreshControl } from 'react-native';
import { ListItem, FAB } from "react-native-elements";
import Icon from 'react-native-vector-icons/FontAwesome';
import { StorageLayerContext } from "../api/storage/StorageLayer";

import { Text, View } from '../components/Themed';
import Task from "../entities/Task";
import { RootTabScreenProps } from '../types';

const TabOneScreen = ({ navigation }: RootTabScreenProps<'TabOne'>) => {
  const [loading, setLoading] = useState(true);
  const [tasks, setTasks] = useState<Task[]>([]);
  const storageLayer = useContext(StorageLayerContext);

  const loadTasks = async () => {
    setLoading(true);
    console.log("load tasks")
    const tasks = await storageLayer?.getAllTasks();
    console.log("tasks", tasks)
    if (tasks !== undefined) {
      setTasks(tasks);
    }
    setLoading(false);
  }

  useEffect(() => {
    loadTasks();
    const unsubscribe = navigation.addListener('focus', loadTasks);
    return unsubscribe;
  }, [])

  return (
    <ScrollView contentContainerStyle={styles.container} refreshControl={<RefreshControl refreshing={loading} onRefresh={loadTasks} />}>
      <Text style={styles.title}>Tasks</Text>
      {loading ? <Text>Loading...</Text> : (
        <View>
          {
            tasks.map((task, i) => (
              <ListItem key={i} bottomDivider onPress={() => navigation.navigate("ViewTask", { task })}>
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
