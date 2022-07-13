import 'react-native-gesture-handler';
import { registerRootComponent } from 'expo';
import { polyfillWebCrypto } from 'expo-standard-web-crypto';
import * as Notifications from "expo-notifications";

polyfillWebCrypto();

Notifications.setNotificationHandler({
    handleNotification: async() => ({
        shouldShowAlert: true,
        shouldPlaySound: true,
        shouldSetBadge: true,
    }),
});

import App from './App';

// registerRootComponent calls AppRegistry.registerComponent('main', () => App);
// It also ensures that whether you load the app in Expo Go or in a native build,
// the environment is set up appropriately
registerRootComponent(App);