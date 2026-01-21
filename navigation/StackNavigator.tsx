import {
  createNativeStackNavigator,
  NativeStackHeaderProps,
} from "@react-navigation/native-stack";
import { useContext, useEffect, useState } from "react";
import { StatusBar } from "react-native";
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
import DropDownPicker from 'react-native-dropdown-picker';
import TestScreen from "../screens/TestScreen";

const Stack = createNativeStackNavigator<RootStackParamList>();
const StackNavigator = () => {
  const storageLayer = useContext(StorageLayerContext);
  const [loading, setLoading] = useState(true);
  const [initialParams, setInitialParams] = useState({});
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const [selectedSortBy, setSelectedSortBy] = useState<SortBy>(SortBy.EntryDate);

  const updateSortBy = async (val: SortBy, props: NativeStackHeaderProps) => {
    if (props.route.name === "Custom View") {
      const { viewId } = (
        props.route as RouteProp<RootStackParamList, "Custom View">
      ).params;
      await storageLayer?.updateViewSortBy(viewId, val);
      props.navigation.setParams({ sortBy: val });
    }
  };

  const loadInitialParams = async () => {
    const view = await storageLayer?.getViewByName("Inbox");
    if (view) {
      setInitialParams({
        viewId: view.id,
        viewName: view.name,
        sortBy: view.sortBy
      });
      setLoading(false);
    }
  }

  useEffect(() => {
    loadInitialParams();
  }, [storageLayer]);

  return loading ? null : (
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
                style={{
                  fontSize: 32,
                  marginLeft: 20,
                  fontWeight: "bold",
                  flex: 1,
                }}
              >
                {props.options.title ?? props.route.name}
              </Text>
              <DropDownPicker
                open={dropdownOpen}
                setOpen={setDropdownOpen}
                value={selectedSortBy}
                setValue={setSelectedSortBy}
                items={Object.entries(SortBy).map(([key, value]) => ({ label: key, value }))}
                containerStyle={{ width: 125 }}
                placeholder="Sort"
                onSelectItem={(item) => item.value && updateSortBy(item.value, props)}
              />
            </View>
          );
        },
      }}
      initialRouteName="Custom View"
    >
      <Stack.Screen name="Review Tasks" component={ReviewTaskScreen} />
      <Stack.Screen name="Settings" component={SettingsScreen} />

      <Stack.Screen name="Add View" component={NewViewScreen} />
      <Stack.Screen
        name="Custom View"
        component={TaskListScreen}
        options={({ route }) => ({ title: route.params.viewName })}
        initialParams={initialParams}
      />
      <Stack.Screen name="Add Task" component={NewTaskScreen} />
      <Stack.Screen name="View Task" component={ViewTaskScreen} />
      <Stack.Screen name="Test" component={TestScreen} />
    </Stack.Navigator>
  );
};

export default StackNavigator;
