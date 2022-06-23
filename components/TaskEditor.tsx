import React, { useState } from "react";
import { Input } from "react-native-elements";
import Task from "../entities/Task";
import { View } from "./Themed";

type TaskEditorProps = {
  task: Task;
};

const TaskEditor: React.FC<TaskEditorProps> = ({ task: initialTask }) => {
  const [task, setTask] = useState<Task>(initialTask);

  return (
    <View>
      <Input
        placeholder='Title'
        value={task.title}
        onChangeText={(title) => setTask({ ...task, title })}
      />
      <Input
        placeholder='Description'
        value={task.description}
        onChangeText={(description) => setTask({ ...task, description })}
      />

    </View>
  );
}

export default TaskEditor;
