import "reflect-metadata";
import 'react-native-gesture-handler';
import React, { useEffect, useState } from "react";
import { StatusBar } from "expo-status-bar";
import { SafeAreaProvider } from "react-native-safe-area-context";

import useCachedResources from "./hooks/useCachedResources";
import useColorScheme from "./hooks/useColorScheme";
import Navigation from "./navigation";
import * as RootNavigation from "./navigation/RootNavigation";

import { Text } from "./components/Themed";
import StorageLayer, { StorageLayerContext } from "./api/storage/StorageLayer";
import SQLiteStorageLayerFactory from "./api/storage/sqlite/SQLiteStorageLayer";

import { PermissionStatus, Platform } from "expo-modules-core";
import * as Notifications from "expo-notifications";
import { UIManager } from "react-native";
import { GestureHandlerRootView } from "react-native-gesture-handler";

if (Platform.OS === 'android') {
  UIManager.setLayoutAnimationEnabledExperimental &&
    UIManager.setLayoutAnimationEnabledExperimental(true);
}

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const [storageLayer, setStorageLayer] = useState<StorageLayer | undefined>();
  const [notificationPermissions, setNotificationPermissions] =
    useState<PermissionStatus>(PermissionStatus.UNDETERMINED);

  const lastNotificationResponse = Notifications.useLastNotificationResponse();
  useEffect(() => {
    if (notificationPermissions !== PermissionStatus.GRANTED) return;
    if (
      lastNotificationResponse &&
      lastNotificationResponse.notification.request.content.data.taskId
    ) {
      RootNavigation.navigate("View Task", {
        taskId:
          lastNotificationResponse.notification.request.content.data.taskId,
      });
    }
  }, [lastNotificationResponse, notificationPermissions]);

  const requestNotificationPermissions = async () => {
    const { status } = await Notifications.requestPermissionsAsync();
    setNotificationPermissions(status);
    return status;
  };

  useEffect(() => {
    requestNotificationPermissions();
  }, []);

  useEffect(() => {
    const connectToStorageLayer = async () => {
      const storageLayer = await SQLiteStorageLayerFactory();
      setStorageLayer(storageLayer);
    };

    connectToStorageLayer();
  }, []);

  if (!isLoadingComplete) {
    return null;
  } else {
    return (
      <GestureHandlerRootView style={{ flex: 1 }}>
        <SafeAreaProvider>
          <StorageLayerContext.Provider value={storageLayer}>
            {storageLayer === undefined ? (
              <Text>Loading...</Text>
            ) : (
              <>
                <Navigation colorScheme={colorScheme} />
                <StatusBar />
              </>
            )}
          </StorageLayerContext.Provider>
        </SafeAreaProvider>
      </GestureHandlerRootView>
    );
  }
}
