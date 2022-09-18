import { useNavigation } from "@react-navigation/native";
import {
  createDrawerNavigator,
  DrawerContentComponentProps,
  DrawerContentScrollView,
  DrawerItem,
  DrawerItemList,
  useDrawerStatus,
} from "@react-navigation/drawer";
import React, { useContext, useEffect, useState } from "react";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { View } from "../entities";

import StackNavigator from "./StackNavigator";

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
      <DrawerItem
        label="All Tasks"
        onPress={() => navigation.navigate("Main", { screen: "All Tasks" })}
      />
      <DrawerItem
        label="Uncompleted Tasks"
        onPress={() =>
          navigation.navigate("Main", { screen: "Uncompleted Tasks" })
        }
      />
      <DrawerItem
        label="Completed Tasks"
        onPress={() =>
          navigation.navigate("Main", { screen: "Completed Tasks" })
        }
      />
      <DrawerItem
        label="Review Tasks"
        onPress={() => navigation.navigate("Main", { screen: "Review Tasks" })}
      />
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

      <DrawerItem
        label="Add View"
        onPress={() => navigation.navigate("Main", { screen: "Add View" })}
      />
    </DrawerContentScrollView>
  );
}

// use RootStackParamList for type safety, propbs want to define in here
const Drawer = createDrawerNavigator();
const DrawerNavigator = () => {
  return (
    <Drawer.Navigator
      screenOptions={{ headerShown: false }}
      drawerContent={(props) => <CustomDrawerContent {...props} />}
    >
      <Drawer.Screen
        name="Main"
        component={StackNavigator}
        options={{ drawerItemStyle: { display: "none" } }}
      />
    </Drawer.Navigator>
  );
};

export default DrawerNavigator;
