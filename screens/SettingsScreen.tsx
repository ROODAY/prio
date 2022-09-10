import React, { useContext } from "react";
import { StyleSheet, Alert } from "react-native";
import { Button } from "@rneui/themed";

import * as FileSystem from "expo-file-system";
import * as DocumentPicker from "expo-document-picker";

import { View } from "../components/Themed";
import { RootStackScreenProps } from "../types";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import Task from "../entities/Task";

export default function SettingsScreen({
  navigation,
}: RootStackScreenProps<"Settings">) {
  const storageLayer = useContext(StorageLayerContext);

  const exportDb = async () => {
    const tasks = await storageLayer?.getAllTasks();
    const tasksString = JSON.stringify(tasks);
    const permissions = await FileSystem.StorageAccessFramework.requestDirectoryPermissionsAsync();
    if (!permissions.granted) {
      return;
    }

    FileSystem.StorageAccessFramework.createFileAsync(
      permissions.directoryUri,
      "tasksBackup.json",
      "application/json"
    )
      .then(async (uri) => {
        await FileSystem.writeAsStringAsync(uri, tasksString, {
          encoding: FileSystem.EncodingType.UTF8,
        });
      })
      .catch(console.error);
  };

  const importDb = async () => {
    const result = await DocumentPicker.getDocumentAsync();
    if (result.type === "success") {
      try {
        const tasksString = await FileSystem.StorageAccessFramework.readAsStringAsync(
          result.uri
        );
        const tasks = JSON.parse(tasksString) as Task[];
        await storageLayer?.importTasks(tasks);
      } catch (e) {
        console.error(e);
      }
    }
  };

  const eraseDb = async () => {
    Alert.alert("WARNING!", "This will delete ALL tasks. Are you sure?", [
      {
        text: "Cancel",
        style: "cancel",
      },
      {
        text: "Delete",
        style: "destructive",
        onPress: () => storageLayer?.deleteAllTasks(),
      },
    ]);
  };

  return (
    <View style={styles.container}>
      <Button onPress={exportDb} title="Export DB" />
      <Button onPress={importDb} title="Import DB" />
      <Button onPress={eraseDb} title="Erase DB" />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    alignItems: "center",
    justifyContent: "center",
    padding: 20,
  },
});
