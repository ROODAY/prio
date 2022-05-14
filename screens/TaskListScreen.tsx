import AsyncStorage from "@react-native-async-storage/async-storage";
import React, { useContext, useEffect, useState } from "react";
import { StyleSheet, ScrollView, RefreshControl } from 'react-native';
import { ListItem, FAB } from "react-native-elements";
import Icon from 'react-native-vector-icons/FontAwesome';

import { Text, View } from '../components/Themed';
import { RootTabScreenProps } from '../types';
import { TasksContext, useTasks } from "../api/SyncApiService";

const TabOneScreen = ({ navigation }: RootTabScreenProps<'TabOne'>) => {
  const [loading, setLoading] = useState<boolean>(false);
  const [userId, setUserId] = useState("");

  const { tasks } = useContext(TasksContext);

  const boundTasks = useTasks();
  useEffect(() => {
    console.log("boundTasks", boundTasks)
  }, [boundTasks])

  useEffect(() => {
    //console.log("context tasks", tasks)
  }, [tasks])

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

  return (
    <ScrollView contentContainerStyle={styles.container} refreshControl={<RefreshControl refreshing={loading} onRefresh={() => {/*loadTasks*/ }} />}>
      <Text style={styles.title}>Tasks</Text>
      {loading ? <Text>Loading...</Text> : (
        <View>
          {
            boundTasks.map((task, i) => (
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
