import DateTimePicker, { Event } from "@react-native-community/datetimepicker";
import React, { useState } from "react";
import { Button } from "react-native-elements";
import { Dimensions } from "react-native";
import { Text, useThemeColor, View, Input } from "./Themed";

type IOSMode = "date" | "time" | "datetime" | "countdown";
type AndroidMode = "date" | "time";

type StyledDateTimePickerProps = {
  date: Date | undefined;
  setDate: (date: Date) => void;
};

export const StyledDateTimePicker: React.FC<StyledDateTimePickerProps> = ({
  date,
  setDate,
}) => {
  const [mode, setMode] = useState<AndroidMode>("date");
  const [show, setShow] = useState(false);

  const onChange = (_event: Event, selectedDate: Date | undefined) => {
    const currentDate = selectedDate;
    setShow(false);
    currentDate && setDate(currentDate);
  };

  const showMode = (currentMode: AndroidMode) => {
    setShow(true);
    setMode(currentMode);
  };

  const showDatepicker = () => {
    showMode("date");
  };

  const showTimepicker = () => {
    showMode("time");
  };

  return (
    <View>
      <Input
        placeholder="Due Date"
        value={date?.toLocaleDateString()}
        onPressIn={showDatepicker}
      />
      <Input
        placeholder="Due Time"
        disabled={!date}
        onPressIn={showTimepicker}
        value={date?.toLocaleTimeString()}
      />
      {show && (
        <DateTimePicker
          testID="dateTimePicker"
          value={date ?? new Date(new Date().toDateString())}
          mode={mode}
          onChange={onChange}
        />
      )}
    </View>
  );
};
