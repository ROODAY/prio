import { useNavigation } from "@react-navigation/native";
import { createDrawerNavigator } from "@react-navigation/drawer";
import { Button } from "@rneui/themed";
import React, { useContext, useEffect, useState } from "react";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { Task, View } from "../entities";
import NewTaskScreen from "../screens/NewTaskScreen";
import SettingsScreen from "../screens/SettingsScreen";
import TaskListScreen from "../screens/TaskListScreen";
import ViewTaskScreen from "../screens/ViewTaskScreen";

// use RootStackParamList for type safety, propbs want to define in here
const Drawer = createDrawerNavigator();
const DrawerNavigator = () => {
  const storageLayer = useContext(StorageLayerContext);
  const [views, setViews] = useState<View[]>([]);
  const navigation = useNavigation();

  useEffect(() => {
    const loadViews = async () => {
      const views = await storageLayer!.getAllViews();
      setViews(views);
    };
  }, []);

  return (
    <Drawer.Navigator>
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
      <Drawer.Screen name="Settings" component={SettingsScreen} />
      {views.map((view) => {
        return (
          <Button
            key={view.id}
            onPress={() =>
              navigation.navigate("Custom View", {
                filter: (task: Task) => true,
              })
            }
          >
            {view.name}
          </Button>
        );
      })}
      <Drawer.Screen
        name="Add View"
        component={NewTaskScreen}
      />
      <Drawer.Screen name="Custom View" component={TaskListScreen} options={{
        drawerItemStyle: {
          display: "none"
        }
      }} />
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
