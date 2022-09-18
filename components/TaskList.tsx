import React from "react";
import { ScrollView, RefreshControl } from "react-native";
import TaskListItem from "../components/TaskListItem";
import Task from "../entities/Task";

type TaskListProps = {
  loading: boolean;
  refreshTasks: (showLoader?: boolean) => void;
  tasks: Task[];
  viewTask: (taskId: string) => void;
};

const TaskList: React.FC<TaskListProps> = ({
  loading,
  refreshTasks,
  tasks,
  viewTask,
}) => {
  return (
    <ScrollView
      refreshControl={
        <RefreshControl
          refreshing={loading}
          onRefresh={() => refreshTasks(true)}
        />
      }
    >
      {tasks
        .sort((i1, i2) => (i1.status == "completed" ? 1 : -1))
        .map((task) => (
          <TaskListItem
            key={task.id}
            task={task}
            taskOnPress={() => viewTask(task.id)}
            refreshParentTasks={refreshTasks}
          />
        ))}
    </ScrollView>
  );
};

export default TaskList;
