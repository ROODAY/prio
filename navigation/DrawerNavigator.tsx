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
import { Tag, View } from "../entities";
import { useThemeColor, View as ViewComponent } from "../components/Themed";

import StackNavigator from "./StackNavigator";

// Move predicate stuff into this file

function CustomDrawerContent(props: DrawerContentComponentProps) {
  const navigation = useNavigation();
  const storageLayer = useContext(StorageLayerContext);
  const [views, setViews] = useState<View[]>([]);
  const textColor = useThemeColor({}, "text");
  const [myDayViewId, setMyDayViewId] = useState("");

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

  useEffect(() => {
    const initMyDay = async () => {
      let tag = await storageLayer?.getTagbyName("My Day");
      if (tag === null) {
        tag = new Tag("My Day");
        await storageLayer?.addTag(tag);
      }

      let view = await storageLayer?.getViewByName("My Day");
      if (view === null) {
        view = new View("My Day");
        if (tag) view.tags = [tag];
        await storageLayer?.addView(view);
      }

      if (view) setMyDayViewId(view.id);
    }

    initMyDay();
  }, []);

  return (
    <DrawerContentScrollView {...props}>
      <DrawerItemList {...props} />
      <DrawerItem
        label="My Day"
        onPress={() =>
          navigation.navigate("Custom View", {
            viewId: myDayViewId, viewName: "My Day", sortBy: "name"
          })

        }
      />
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
      <ViewComponent
        style={{
          borderBottomColor: textColor,
          borderBottomWidth: 2,
        }}
      />
      {views.map((view) => (
        <DrawerItem
          key={view.id}
          label={view.name}
          onPress={() =>
            navigation.navigate("Custom View", {
              viewId: view.id, viewName: view.name, sortBy: view.sortBy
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
