import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StatusBar } from 'expo-status-bar';
import { useState } from 'react';
import { Platform, StyleSheet } from 'react-native';
import { Input, Button } from 'react-native-elements';

import EditScreenInfo from '../components/EditScreenInfo';
import { Text, View } from '../components/Themed';
import Config from '../constants/Config';
import { RootStackParamList } from '../types';

const ViewTaskScreen = ({ route, navigation }: NativeStackScreenProps<RootStackParamList, "ViewTask">) => {
    const { task } = route.params;
    console.log("task", task)

    const deleteTask = async () => {
        await fetch(`${Config.API_BASE_URL}/tasks/${task._id}`, {
            method: "DELETE",
            mode: "cors",
        }).catch(err => alert(err));
        navigation.goBack();
    }

    return (
        <View style={styles.container}>
            <Text>{task.description}</Text>
            <Text>{task.priority}</Text>
            <Text>{task.dueDate}</Text>
            <Text>{task.notes}</Text>
            <Button onPress={deleteTask} title="Delete" />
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

export default ViewTaskScreen;
