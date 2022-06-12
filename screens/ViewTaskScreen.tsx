import { NativeStackScreenProps } from '@react-navigation/native-stack';
import { StyleSheet } from 'react-native';
import { Button } from 'react-native-elements';

import { Text, View } from '../components/Themed';
import { RootStackParamList } from '../types';

const ViewTaskScreen = ({ route, navigation }: NativeStackScreenProps<RootStackParamList, "ViewTask">) => {
  const { task } = route.params;

  const deleteTask = async () => {
    navigation.goBack();
  }

  return (
    <View style={styles.container}>
      <Text>Title: {task.title}</Text>
      <Text>Description: {task.description}</Text>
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
