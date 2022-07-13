/**
 * If you are not familiar with React Navigation, refer to the "Fundamentals" guide:
 * https://reactnavigation.org/docs/getting-started
 *
 */
import { FontAwesome } from '@expo/vector-icons';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { NavigationContainer, DefaultTheme, DarkTheme } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { createDrawerNavigator } from '@react-navigation/drawer';
import * as React from 'react';
import { ColorSchemeName, Pressable } from 'react-native';
import { Button } from "react-native-elements";

import Colors from '../constants/Colors';
import useColorScheme from '../hooks/useColorScheme';
import NewTaskScreen from '../screens/NewTaskScreen';
import SettingsScreen from '../screens/SettingsScreen';
import NotFoundScreen from '../screens/NotFoundScreen';
import TaskListScreen from '../screens/TaskListScreen';
import ViewTaskScreen from "../screens/ViewTaskScreen";
import { RootStackParamList, RootTabParamList, RootTabScreenProps } from '../types';
import LinkingConfiguration from './LinkingConfiguration';
import { navigationRef } from './RootNavigation';

export default function Navigation({ colorScheme }: { colorScheme: ColorSchemeName }) {
  return (
    <NavigationContainer
      linking={LinkingConfiguration}
      theme={colorScheme === 'dark' ? DarkTheme : DefaultTheme}
      ref={navigationRef}>
      <DrawerNavigator />
    </NavigationContainer>
  );
}

/**
 * A root stack navigator is often used for displaying modals on top of all other content.
 * https://reactnavigation.org/docs/modal
 */
const Stack = createNativeStackNavigator<RootStackParamList>();

function RootNavigator() {
  return (
    <Stack.Navigator>
      <Stack.Screen name="TaskList" component={TaskListScreen} options={{ headerShown: false }} />
      <Stack.Group screenOptions={{ presentation: 'modal' }}>
        <Stack.Screen name="Add Task" component={NewTaskScreen} />
      </Stack.Group>
      <Stack.Group screenOptions={{ presentation: 'modal' }}>
        <Stack.Screen name="View Task" component={ViewTaskScreen} />
      </Stack.Group>
    </Stack.Navigator>
  );
}

// use RootStackParamList for type safety, propbs want to define in here
const Drawer = createDrawerNavigator();
const DrawerNavigator = () => (
  <Drawer.Navigator>
    <Drawer.Screen name="All Tasks" component={TaskListScreen} />
    <Drawer.Screen name="Completed Tasks">
      {props => <TaskListScreen {...props} predicate={(task) => task.status === "completed"} />}
    </Drawer.Screen>
    <Drawer.Screen name="Uncompleted Tasks">
      {props => <TaskListScreen {...props} predicate={(task) => task.status !== "completed"} />}
    </Drawer.Screen>
    <Drawer.Screen name="Settings" component={SettingsScreen} />
    <Drawer.Screen name="Add Task" component={NewTaskScreen} options={{
      drawerItemStyle: { display: "none" }
    }} />
    <Drawer.Screen name="View Task" component={ViewTaskScreen} options={{
      drawerItemStyle: { display: "none" }
    }} />
  </Drawer.Navigator>
)
