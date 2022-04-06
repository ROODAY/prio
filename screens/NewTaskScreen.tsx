import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';

import EditScreenInfo from '../components/EditScreenInfo';
import { Text, View } from '../components/Themed';
import Config from '../constants/Config';
import { RootStackParamList } from '../types';

type Task = {
    description: string;
    priority: string;
    dueDate: string;
    notes: string;
}

const emptyTask: Task = {
    description: '',
    priority: '',
    dueDate: '',
    notes: ''
}

const NewTaskScreen = ({ navigation }: NativeStackScreenProps<RootStackParamList>) => {
    const [taskData, setTaskData] = useState<Task>(emptyTask);

    const uploadTask = async () => {
        await fetch(`${Config.API_BASE_URL}/tasks/add`, {
            method: "POST",
            mode: "cors",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(taskData),
        }).catch(err => alert(err));
        navigation.goBack();
    }

    return (
        <View style={styles.container}>
            <Input
                placeholder='Task Name'
                value={taskData.description}
                onChangeText={(description) => setTaskData({ ...taskData, description })}
                style={{ color: "white" }}
            />
            <Input
                placeholder='Task Priority'
                value={taskData.priority}
                onChangeText={(priority) => setTaskData({ ...taskData, priority })}
                style={{ color: "white" }}
            />
            <Input
                placeholder='Task Due Date'
                value={taskData.dueDate}
                onChangeText={(dueDate) => setTaskData({ ...taskData, dueDate })}
                style={{ color: "white" }}
            />
            <Input
                placeholder='Task Notes'
                value={taskData.notes}
                onChangeText={(notes) => setTaskData({ ...taskData, notes })}
                style={{ color: "white" }}
            />
            <Button onPress={uploadTask} title="save" />
        </View>
    );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
    },
    title: {
        fontSize: 20,
        fontWeight: 'bold',
    },
    separator: {
        marginVertical: 30,
        height: 1,
        width: '80%',
    },
});

export default NewTaskScreen;
