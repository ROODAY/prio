import React from "react";
import { ScrollView, RefreshControl } from "react-native";
import TaskListItem from "../components/TaskListItem";
import Task from "../entities/Task";
import DraggableFlatList, { ScaleDecorator, RenderItemParams } from "react-native-draggable-flatlist"
import { TouchableOpacity } from "react-native-gesture-handler";

type TaskListProps = {
  loading: boolean;
  refreshTasks: (showLoader?: boolean) => void;
  tasks: Task[];
  viewTask: (taskId: string) => void;
  setTasks: React.Dispatch<React.SetStateAction<Task[]>>
};

const TaskList: React.FC<TaskListProps> = ({
  loading,
  refreshTasks,
  tasks,
  viewTask,
  setTasks
}) => {

  const renderItem = ({ item, drag, isActive }: RenderItemParams<Task>) => (
    <ScaleDecorator>
      <TouchableOpacity
        onLongPress={drag}
        disabled={isActive}>
        <TaskListItem
          task={item}
          taskOnPress={() => viewTask(item.id)}
          refreshParentTasks={refreshTasks}
        />
      </TouchableOpacity>
    </ScaleDecorator>
  )

  return (
    <ScrollView
      refreshControl={
        <RefreshControl
          refreshing={loading}
          onRefresh={() => refreshTasks(true)}
        />
      }
    >
      <DraggableFlatList
        data={tasks}
        onDragEnd={({ data }) => setTasks(data)}
        renderItem={renderItem}
        keyExtractor={(item) => item.id}

      />
      {/*tasks
        .sort((i1, i2) => (i1.status == "completed" ? 1 : -1))
        .map((task) => (
          <TaskListItem
            key={task.id}
            task={task}
            taskOnPress={() => viewTask(task.id)}
            refreshParentTasks={refreshTasks}
          />
        ))*/}
    </ScrollView>
  );
};

export default TaskList;
