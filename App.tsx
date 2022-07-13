import "reflect-metadata";
import React, { useContext, useEffect, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import useCachedResources from './hooks/useCachedResources';
import useColorScheme from './hooks/useColorScheme';
import Navigation from './navigation';

import { Button } from 'react-native-elements';
import { Text } from './components/Themed';
import StorageLayer, { StorageLayerContext } from './api/storage/StorageLayer';
import SQLiteStorageLayerFactory from './api/storage/sqlite/SQLiteStorageLayer';

import { PermissionStatus } from 'expo-modules-core';
import * as Notifications from 'expo-notifications';
import { Notification } from 'expo-notifications';

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const [storageLayer, setStorageLayer] = useState<StorageLayer | undefined>()
  const [notificationPermissions, setNotificationPermissions] = useState<PermissionStatus>(
    PermissionStatus.UNDETERMINED,
  );

  const scheduleNotification = (seconds: number) => {
    const schedulingOptions = {
      content: {
        title: 'This is a notification',
        body: 'This is the body',
        sound: true,
        priority: Notifications.AndroidNotificationPriority.HIGH,
        color: 'blue',
      },
      trigger: {
        seconds: seconds,
      },
    };
    Notifications.scheduleNotificationAsync(schedulingOptions).then(str => console.log("ree", str));
  };

  const handleNotification = (notification: Notification) => {
    const { title } = notification.request.content;
  };

  const requestNotificationPermissions = async () => {
    const { status } = await Notifications.requestPermissionsAsync();
    setNotificationPermissions(status);
    return status;
  };

  useEffect(() => {
    requestNotificationPermissions();
  }, []);

  useEffect(() => {
    if (notificationPermissions !== PermissionStatus.GRANTED) return;
    const listener = Notifications.addNotificationReceivedListener(handleNotification);
    return () => listener.remove();
  }, [notificationPermissions]);

  useEffect(() => {
    const connectToStorageLayer = async () => {
      const storageLayer = await SQLiteStorageLayerFactory();
      setStorageLayer(storageLayer);
    }

    connectToStorageLayer();
  }, []);

  if (!isLoadingComplete) {
    return null;
  } else {
    return (
      <SafeAreaProvider>
        <StorageLayerContext.Provider value={storageLayer}>
          {storageLayer === undefined ? <Text>Loading...</Text> : (
            <>
              <Navigation colorScheme={colorScheme} />
              <StatusBar />
              <Button onPress={() => scheduleNotification(1)} title="Notify" />
            </>
          )}
        </StorageLayerContext.Provider>
      </SafeAreaProvider>
    );
  }
}
