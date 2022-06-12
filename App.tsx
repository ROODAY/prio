
import React, { useContext, useEffect, useState } from 'react';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import useCachedResources from './hooks/useCachedResources';
import useColorScheme from './hooks/useColorScheme';
import Navigation from './navigation';



import GoogleSignInButton from "./components/SignInWithGoogleButton";
import RealmContext from './components/RealmContext';
import { Button } from 'react-native-elements';

export default function App() {
  const isLoadingComplete = useCachedResources();
  const colorScheme = useColorScheme();
  const realm = useContext(RealmContext);
  const [loggedIn, setLoggedIn] = useState(false);

  if (!isLoadingComplete) {
    return null;
  } else {
    return (
      <SafeAreaProvider>
        <Navigation colorScheme={colorScheme} />
        <StatusBar />
        {loggedIn ? (
          <Button onPress={async () => {
            await realm.currentUser!.logOut()
            setLoggedIn(false);
          }} title="Logout" />
        ) : (
          <GoogleSignInButton onLogin={() => setLoggedIn(true)} />
        )}
      </SafeAreaProvider>
    );
  }
}
