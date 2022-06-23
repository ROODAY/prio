import React from "react"
import { ScrollView, RefreshControl } from "react-native"
import { ListItem } from "react-native-elements"
import Task from "../entities/Task"

type TaskListProps = {
  loading: boolean;
  resfreshTasks: () => void;
  tasks: Task[];
  viewTask: (taskId: string) => void;
}

const TaskList: React.FC<TaskListProps> = ({ loading, resfreshTasks, tasks, viewTask }) => {
  return (
    <ScrollView refreshControl={<RefreshControl refreshing={loading} onRefresh={resfreshTasks} />}>
      {
        tasks.map((task, i) => (
          <ListItem key={i} bottomDivider onPress={() => viewTask(task.id)}>
            <ListItem.Content>
              <ListItem.Title>{task.title}</ListItem.Title>
              <ListItem.Subtitle>{task.status}</ListItem.Subtitle>
              <ListItem.Subtitle>{task.description}</ListItem.Subtitle>
            </ListItem.Content>
          </ListItem>
        ))
      }
    </ScrollView>
  )
}

export default TaskList;
