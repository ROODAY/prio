import React from "react";
import { ScrollView, RefreshControl } from "react-native";
import { ListItem } from "react-native-elements";
import TaskListItem from "../components/TaskListItem";
import Task from "../entities/Task";

type TaskListProps = {
  loading: boolean;
  resfreshTasks: () => void;
  tasks: Task[];
  viewTask: (taskId: string) => void;
};

const TaskList: React.FC<TaskListProps> = ({
  loading,
  resfreshTasks,
  tasks,
  viewTask,
}) => {
  return (
    <ScrollView
      refreshControl={
        <RefreshControl refreshing={loading} onRefresh={resfreshTasks} />
      }
    >
      {tasks.map((task) => (
        <TaskListItem
          key={task.id}
          task={task}
          taskOnPress={() => viewTask(task.id)}
        />
      ))}
    </ScrollView>
  );
};

export default TaskList;
