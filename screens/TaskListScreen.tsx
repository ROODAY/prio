import AsyncStorage from "@react-native-async-storage/async-storage";
import React, { useEffect, useState } from "react";
import { StyleSheet, ScrollView, RefreshControl } from 'react-native';
import { ListItem, Button, FAB } from "react-native-elements";
import Icon from 'react-native-vector-icons/FontAwesome';

import { Text, View } from '../components/Themed';
import Config from "../constants/Config";
import { RootTabScreenProps } from '../types';

const TabOneScreen = ({ navigation }: RootTabScreenProps<'TabOne'>) => {
  const [tasks, setTasks] = useState<any[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [userId, setUserId] = useState("");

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

  const loadTasks = () =>
    fetch(`${Config.API_BASE_URL}/tasks`, {
      method: "GET",
      headers: {
        "Authorization": userId
      }
    })
      .then(res => { console.log(res); return res.json() })
      .then(tasks => setTasks(tasks))
      .catch(err => console.error(err))
      .finally(() => setLoading(false));

  useEffect(() => {
    const unsubscribe = navigation.addListener('focus', () => {
      loadTasks();
    });
    loadTasks();
    return unsubscribe;
  }, [navigation, userId]);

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
