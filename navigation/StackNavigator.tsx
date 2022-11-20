import { createNativeStackNavigator, NativeStackHeaderProps } from "@react-navigation/native-stack";
import React, { useContext, useEffect, useState } from "react";
import { StatusBar } from "react-native";
import { Task } from "../entities";
import NewTaskScreen from "../screens/NewTaskScreen";
import NewViewScreen from "../screens/NewViewScreen";
import ReviewTaskScreen from "../screens/ReviewTaskScreen";
import SettingsScreen from "../screens/SettingsScreen";
import TaskListScreen from "../screens/TaskListScreen";
import ViewTaskScreen from "../screens/ViewTaskScreen";
import { Text, View } from "../components/Themed";
import { Button, Icon } from "@rneui/themed";
import { DrawerActions, RouteProp } from "@react-navigation/native";
import { RootStackParamList, SortBy } from "../types";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { RotateInUpLeft } from "react-native-reanimated";

const Stack = createNativeStackNavigator<RootStackParamList>();
const StackNavigator = () => {
  const storageLayer = useContext(StorageLayerContext);

  const updateSortBy = async (val: SortBy, props: NativeStackHeaderProps) => {
    if (props.route.name === "Custom View") {
      const { viewId } = (props.route as RouteProp<RootStackParamList, "Custom View">).params;
      await storageLayer?.updateViewSortBy(viewId, val);
      props.navigation.setParams({ sortBy: val })
    }
  }

  return (
    <Stack.Navigator
      screenOptions={{
        header: (props) => {
          return (
            <View
              style={{
                flexDirection: "row",
                marginTop: StatusBar.currentHeight,
              }}
            >
              <Button
                onPress={() =>
                  props.navigation.dispatch(DrawerActions.openDrawer())
                }
              >
                <Icon name="menu" color="white" />
              </Button>
              <Text
                style={{ fontSize: 32, marginLeft: 20, fontWeight: "bold" }}
              >
                {props.options.title ?? props.route.name}
                <Button title="Sort By Due Date" onPress={() => updateSortBy("dueDate", props)} />
              </Text>
            </View>
          );
        },
      }}
    >
      <Stack.Screen name="All Tasks" component={TaskListScreen} />
      <Stack.Screen name="Completed Tasks">
        {(props) => (
          <TaskListScreen
            {...props}
            predicate={(task: Task) => task.status === "completed"}
          />
        )}
      </Stack.Screen>
      <Stack.Screen name="Uncompleted Tasks">
        {(props) => (
          <TaskListScreen
            {...props}
            predicate={(task: Task) => task.status !== "completed"}
          />
        )}
      </Stack.Screen>
      <Stack.Screen name="Review Tasks" component={ReviewTaskScreen} />
      <Stack.Screen name="Settings" component={SettingsScreen} />

      <Stack.Screen name="Add View" component={NewViewScreen} />
      <Stack.Screen name="Custom View" component={TaskListScreen} options={({ route }) =>
        ({ title: route.params.viewName })} />
      <Stack.Screen name="Add Task" component={NewTaskScreen} />
      <Stack.Screen name="View Task" component={ViewTaskScreen} />
    </Stack.Navigator>
  );
};

export default StackNavigator;
