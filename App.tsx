
import React, { useContext, useEffect, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import useCachedResources from './hooks/useCachedResources';
import useColorScheme from './hooks/useColorScheme';
import Navigation from './navigation';
import { Task } from './types';
import { SyncApiServiceContext, TasksContext } from './api/SyncApiService';

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const syncApiService = useContext(SyncApiServiceContext);
  const [tasks, setTasks] = useState<Task[]>([]);

  useEffect(() => {
    const loadInitialTasks = async () => setTasks(await syncApiService.client.sync());
    loadInitialTasks();
  }, [])

  useEffect(() => {
    //console.log("received new tasks at root", tasks)
  }, [tasks]);

  if (!isLoadingComplete) {
    return null;
  } else {
    return (
      <SafeAreaProvider>
        <TasksContext.Provider value={{ tasks, setTasks }}>
          <Navigation colorScheme={colorScheme} />
          <StatusBar />
        </TasksContext.Provider>
      </SafeAreaProvider>
    );
  }
}
