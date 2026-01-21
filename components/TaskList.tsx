import React, { useCallback, useState } from "react";
import TaskListItem from "../components/TaskListItem";
import Task from "../entities/Task";
import DraggableFlatList, {
  ScaleDecorator,
  RenderItemParams,
} from "react-native-draggable-flatlist";
import { RefreshControl, TouchableOpacity } from "react-native-gesture-handler";
import * as Haptics from 'expo-haptics';
import { View } from "react-native";

type TaskListProps = {
  loading: boolean;
  refreshTasks: (showLoader?: boolean) => void;
  tasks: Task[];
  viewTask: (taskId: string) => void;
  setTasks: (tasks: Task[]) => void;
};

const TaskList: React.FC<TaskListProps> = ({
  loading,
  refreshTasks,
  tasks,
  viewTask,
  setTasks,
}) => {
  const [isDragging, setIsDragging] = useState(false);

  const renderItem = ({ item, drag, isActive }: RenderItemParams<Task>) => {
    return (
      <ScaleDecorator>
        <TouchableOpacity onLongPress={() => {
          Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Heavy);
          drag()
        }}
          onPressOut={() => console.log("press out")}
          disabled={isActive}>
          <TaskListItem
            task={item}
            taskOnPress={() => {/*viewTask(item.id)*/ }}
            refreshParentTasks={refreshTasks}
          />
        </TouchableOpacity>
      </ScaleDecorator>
    );
  }

  return (
    <DraggableFlatList
      data={tasks}
      onDragBegin={() => setIsDragging(true)}
      onDragEnd={({ data }) => {
        setTasks(data);
        setTimeout(() => {
          setIsDragging(false);
        }, 0);
      }}
      renderItem={renderItem}
      keyExtractor={(item) => item.id}
      refreshControl={
        <RefreshControl
          enabled={!isDragging}
          refreshing={loading}
          onRefresh={() => refreshTasks(true)}
        />
      }
      containerStyle={{
        flex: 1
      }}
    />
  );
};

export default TaskList;
