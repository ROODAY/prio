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

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const [storageLayer, setStorageLayer] = useState<StorageLayer | undefined>()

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
            </>
          )}
        </StorageLayerContext.Provider>
      </SafeAreaProvider>
    );
  }
}
