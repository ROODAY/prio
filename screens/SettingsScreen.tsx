import React, { useEffect, useState } from 'react';
import { StyleSheet, TouchableOpacity } from 'react-native';
import { Button, Input } from 'react-native-elements';
import AsyncStorage from '@react-native-async-storage/async-storage';

import * as Sharing from 'expo-sharing';
import * as FileSystem from 'expo-file-system';

import { Text, View } from '../components/Themed';
import { RootStackScreenProps } from '../types';

export default function SettingsScreen({ navigation }: RootStackScreenProps<'Settings'>) {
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

  const saveUserId = async () => {
    try {
      await AsyncStorage.setItem('userId', userId)
    } catch (e) {
      console.error(e);
    }
  }


  return (
    <View style={styles.container}>
      <Text style={styles.title}>Set your UUID here.</Text>
      <Input
        placeholder='Task Name'
        value={userId}
        onChangeText={setUserId}
      />
      <Button onPress={saveUserId} title="save" />
      <Button onPress={async () => {
        await Sharing.shareAsync(
          FileSystem.documentDirectory + 'SQLite/prioTasks',
          { dialogTitle: 'share or copy your DB via' }
        ).catch(error => {
          console.log(error);
        })
      }} title="Backup db" />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 20,
  },
  title: {
    fontSize: 20,
    fontWeight: 'bold',
  },
  link: {
    marginTop: 15,
    paddingVertical: 15,
  },
  linkText: {
    fontSize: 14,
    color: '#2e78b7',
  },
});
