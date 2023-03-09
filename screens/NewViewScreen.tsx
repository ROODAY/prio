import { NativeStackScreenProps } from "@react-navigation/native-stack";
import { useContext, useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import { Button } from "@rneui/themed";
import AutocompleteTags from "react-native-autocomplete-tags";

import { View, Input, useThemeColor } from "../components/Themed";
import { RootStackParamList } from "../types";
import { Tag, View as TaskView } from "../entities";
import { StorageLayerContext } from "../api/storage/StorageLayer";
import { StyledDateTimePicker } from "../components/StyledDateTimePicker";
import * as Notifications from "expo-notifications";

import Pred, { Predicate, tryParse } from "../predicates/Predicate";
import React from "react";

const NewViewScreen = ({
  navigation,
}: NativeStackScreenProps<RootStackParamList>) => {
  const [view, setView] = useState<TaskView>(new TaskView());
  const storageLayer = useContext(StorageLayerContext);
  const [tags, setTags] = useState<Tag[]>([]);
  const textColor = useThemeColor({}, "text");

  useEffect(() => {
    const loadTags = async () => {
      const tags = await storageLayer!.getAllTags();
      setTags(tags);
    };

    loadTags();
    if (view.tags === undefined) setView({ ...view, tags: [] });
  }, []);

  const uploadview = async () => {
    const predicate = JSON.stringify(
      new Pred.And(view.tags.map((tag) => new Pred.Tag(tag)))
    );
    await storageLayer?.addView({ ...view, predicate });
    setView({ ...new TaskView(), tags: [] });
    navigation.goBack();
  };

  if (view.tags === undefined) return null;

  return (
    <View style={styles.container}>
      <Input
        placeholder="Name"
        value={view.name}
        onChangeText={(name) => setView({ ...view, name })}
      />
      <AutocompleteTags
        tags={view.tags}
        inputProps={{
          placeholder: "Add a tag...",
          placeholderTextColor: textColor,
        }}
        inputStyle={{
          color: textColor,
        }}
        suggestions={tags}
        onChangeTags={(tags) => setView({ ...view, tags })}
        onAddNewTag={(input: string) => {
          const newTag = new Tag(input);
          const tags = [...view.tags, newTag];
          setView({ ...view, tags });
        }}
        suggestionExtractor={(tag: Tag) => tag.name}
        labelExtractor={(tag: Tag) => tag.name}
      />
      <Button
        disabled={!view.name || view.tags.length === 0}
        onPress={uploadview}
        title="Add"
      />
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
  },
});

export default NewViewScreen;
