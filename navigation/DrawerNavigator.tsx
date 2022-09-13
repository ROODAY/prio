import { useNavigation } from "@react-navigation/native";
import {
  createDrawerNavigator,
  DrawerContentComponentProps,
  DrawerContentScrollView,
  DrawerItem,
  DrawerItemList,
  useDrawerStatus,
} from "@react-navigation/drawer";
import { Button } from "@rneui/themed";
import React, { useContext, useEffect, useState } from "react";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { Task, View } from "../entities";
import NewTaskScreen from "../screens/NewTaskScreen";
import SettingsScreen from "../screens/SettingsScreen";
import TaskListScreen from "../screens/TaskListScreen";
import ViewTaskScreen from "../screens/ViewTaskScreen";
import NewViewScreen from "../screens/NewViewScreen";
import ReviewTaskScreen from "../screens/ReviewTaskScreen";

function CustomDrawerContent(props: DrawerContentComponentProps) {
  const navigation = useNavigation();
  const storageLayer = useContext(StorageLayerContext);
  const [views, setViews] = useState<View[]>([]);

  const drawerStatus = useDrawerStatus();

  const loadViews = async () => {
    const views = await storageLayer!.getAllViews();
    setViews(views);
  };

  useEffect(() => {
    if (drawerStatus === "open") {
      loadViews();
    }
  }, [drawerStatus]);

  return (
    <DrawerContentScrollView {...props}>
      <DrawerItemList {...props} />
      {views.map((view) => (
        <DrawerItem
          key={view.id}
          label={view.name}
          onPress={() =>
            navigation.navigate("Custom View", {
              viewId: view.id,
            })
          }
        />
      ))}
    </DrawerContentScrollView>
  );
}

// use RootStackParamList for type safety, propbs want to define in here
const Drawer = createDrawerNavigator();
const DrawerNavigator = () => {
  return (
    <Drawer.Navigator
      drawerContent={(props) => <CustomDrawerContent {...props} />}
    >
      <Drawer.Screen name="All Tasks" component={TaskListScreen} />
      <Drawer.Screen name="Completed Tasks">
        {(props) => (
          <TaskListScreen
            {...props}
            predicate={(task: Task) => task.status === "completed"}
          />
        )}
      </Drawer.Screen>
      <Drawer.Screen name="Uncompleted Tasks">
        {(props) => (
          <TaskListScreen
            {...props}
            predicate={(task: Task) => task.status !== "completed"}
          />
        )}
      </Drawer.Screen>
      <Drawer.Screen name="Review Tasks" component={ReviewTaskScreen} />
      <Drawer.Screen name="Settings" component={SettingsScreen} />

      <Drawer.Screen name="Add View" component={NewViewScreen} />
      <Drawer.Screen
        name="Custom View"
        component={TaskListScreen}
        options={{
          drawerItemStyle: {
            display: "none",
          },
        }}
      />
      <Drawer.Screen
        name="Add Task"
        component={NewTaskScreen}
        options={{
          drawerItemStyle: { display: "none" },
        }}
      />
      <Drawer.Screen
        name="View Task"
        component={ViewTaskScreen}
        options={{
          drawerItemStyle: { display: "none" },
        }}
      />
    </Drawer.Navigator>
  );
};

export default DrawerNavigator;

/* <React.Fragment>
        y
        <Button title="test" />
      </React.Fragment>*/
