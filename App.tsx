
import React, { useContext, useEffect, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import useCachedResources from './hooks/useCachedResources';
import useColorScheme from './hooks/useColorScheme';
import Navigation from './navigation';



import GoogleSignInButton from "./components/SignInWithGoogleButton";
import { realmApp, RealmContext } from './components/realm';
import { Button } from 'react-native-elements';

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const [loggedIn, setLoggedIn] = useState(false);
  const [realm, setRealm] = useState<Realm | undefined>(undefined);

  if (!isLoadingComplete) {
    return null;
  } else {
    return (
      <SafeAreaProvider>
        <RealmContext.Provider value={realm}>
          <Navigation colorScheme={colorScheme} />
          <StatusBar />
        </RealmContext.Provider>
        {loggedIn ? (
          <Button onPress={async () => {
            await realmApp.currentUser!.logOut()
            realm!.removeAllListeners();
            setLoggedIn(false);
          }} title="Logout" />
        ) : (
          <GoogleSignInButton onLogin={(realm: Realm) => {
            setLoggedIn(true);
            setRealm(realm);
          }} />
        )}
      </SafeAreaProvider>
    );
  }
}
