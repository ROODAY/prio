import {
  DrawerActions,
  StackActions,
  useNavigation,
} from "@react-navigation/native";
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
import { Tag, Task, View } from "../entities";
import { useThemeColor, View as ViewComponent } from "../components/Themed";

import Pred, { Predicate, tryParse } from "../predicates/Predicate";

import StackNavigator from "./StackNavigator";
import { COMPLETED_TAG_NAME, MY_DAY_TAG_NAME } from "../constants/Strings";

import * as FileSystem from "expo-file-system";
import * as Sharing from "expo-sharing";
import { SortBy } from "../types";

type BuiltInViewIds = {
  inboxViewId: string;
  allTasksViewId: string;
  uncompletedTasksViewId: string;
  completedTasksViewId: string;
  myDayViewId: string;
};

function CustomDrawerContent(props: DrawerContentComponentProps) {
  const navigation = useNavigation();
  const storageLayer = useContext(StorageLayerContext);
  const [views, setViews] = useState<View[]>([]);
  const textColor = useThemeColor({}, "text");
  const [builtInViewIds, setBuiltInViewIds] = useState<BuiltInViewIds>({
    inboxViewId: "",
    allTasksViewId: "",
    uncompletedTasksViewId: "",
    completedTasksViewId: "",
    myDayViewId: "",
  });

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
    const initBuiltInTags = async () => {
      if (storageLayer === undefined) return;

      await storageLayer.getOrAddTagByName(COMPLETED_TAG_NAME);
      await storageLayer.getOrAddTagByName(MY_DAY_TAG_NAME);
    };

    const initView = async (
      viewName: string,
      predicate: Predicate
    ): Promise<string> => {
      let view = await storageLayer?.getViewByName(viewName);
      if (view === null) {
        view = new View(viewName);
        view.predicate = JSON.stringify(predicate);
        view.sortBy = SortBy.EntryDate;
        await storageLayer?.addView(view);
      }

      return new Promise((resolve, reject) => {
        if (view) resolve(view.id);
        else reject(`Failed to create view: ${viewName}`);
      });
    };

    const initBuiltInViews = async () => {
      if (storageLayer === undefined) return;
      await initBuiltInTags();
      const allTags = await storageLayer.getAllTags();
      const getTagbyName = (name: string): Tag => {
        const tag = allTags.find((t) => t.name === name);
        if (tag === undefined) throw new Error(`tag: ${name} not found!`);
        return tag;
      };

      const inboxViewId = await initView(
        "Inbox",
        new Pred.NoTag(),
      )
      const allTasksViewId = await initView(
        "All Tasks",
        new Pred.Boolean(true)
      );
      const uncompletedTasksViewId = await initView(
        "Uncompleted Tasks",
        new Pred.Not(new Pred.Tag(getTagbyName(COMPLETED_TAG_NAME)))
      );
      const completedTasksViewId = await initView(
        "Completed Tasks",
        new Pred.Tag(getTagbyName(COMPLETED_TAG_NAME))
      );
      const myDayViewId = await initView(
        "My Day",
        new Pred.And([
          new Pred.Tag(getTagbyName(MY_DAY_TAG_NAME)),
          new Pred.Not(new Pred.Tag(getTagbyName(COMPLETED_TAG_NAME))),
        ])
      );

      setBuiltInViewIds({
        inboxViewId,
        allTasksViewId,
        uncompletedTasksViewId,
        completedTasksViewId,
        myDayViewId,
      });
    };

    initBuiltInViews();
  }, [storageLayer]);

  return (
    <DrawerContentScrollView {...props}>
      <DrawerItemList {...props} />
      <DrawerItem
        label="Inbox"
        onPress={() => {
          navigation.dispatch(
            StackActions.push("Custom View", {
              viewId: builtInViewIds.inboxViewId,
              viewName: "Inbox",
              sortBy: "name",
            })
          );
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <DrawerItem
        label="My Day"
        onPress={() => {
          navigation.dispatch(
            StackActions.push("Custom View", {
              viewId: builtInViewIds.myDayViewId,
              viewName: "My Day",
              sortBy: "name",
            })
          );
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <DrawerItem
        label="All Tasks"
        onPress={() => {
          navigation.dispatch(
            StackActions.push("Custom View", {
              viewId: builtInViewIds.allTasksViewId,
              viewName: "All Tasks",
              sortBy: "name",
            })
          );
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <DrawerItem
        label="Uncompleted Tasks"
        onPress={() => {
          navigation.dispatch(
            StackActions.push("Custom View", {
              viewId: builtInViewIds.uncompletedTasksViewId,
              viewName: "Uncompleted Tasks",
              sortBy: "name",
            })
          );
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <DrawerItem
        label="Completed Tasks"
        onPress={() => {
          navigation.dispatch(
            StackActions.push("Custom View", {
              viewId: builtInViewIds.completedTasksViewId,
              viewName: "Completed Tasks",
              sortBy: "name",
            })
          );
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <DrawerItem
        label="Review Tasks"
        onPress={() => {
          navigation.dispatch(StackActions.push("Review Tasks"));
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />
      <ViewComponent
        style={{
          borderBottomColor: textColor,
          borderBottomWidth: 2,
        }}
      />
      {views
        .filter((view) => !Object.values(builtInViewIds).includes(view.id))
        .map((view) => (
          <DrawerItem
            key={view.id}
            label={view.name}
            onPress={() => {
              navigation.dispatch(
                StackActions.push("Custom View", {
                  viewId: view.id,
                  viewName: view.name,
                  sortBy: view.sortBy,
                })
              );
              navigation.dispatch(DrawerActions.closeDrawer());
            }}
          />
        ))}
      <ViewComponent
        style={{
          borderBottomColor: textColor,
          borderBottomWidth: 2,
        }}
      />

      <DrawerItem
        label="Add View"
        onPress={() => {
          navigation.dispatch(StackActions.push("Add View"));
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
      />

      <DrawerItem
        label="Backup DB"
        onPress={async () => {
          await Sharing.shareAsync(
            FileSystem.documentDirectory + "SQLite/prioTasks",
            { dialogTitle: "share or copy your DB via" }
          ).catch((error) => {
            console.log(error);
          });
        }}
      />
      <DrawerItem
        label="Test"
        onPress={() => {
          navigation.dispatch(StackActions.push("Test"));
          navigation.dispatch(DrawerActions.closeDrawer());
        }}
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
