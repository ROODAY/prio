import DateTimePicker, { Event } from '@react-native-community/datetimepicker';
import React, { useState } from 'react';
import { Button, Input } from 'react-native-elements';
import { Dimensions } from 'react-native';
import { Text, View } from './Themed';

type IOSMode = 'date' | 'time' | 'datetime' | 'countdown';
type AndroidMode = 'date' | 'time';

export const StyledDateTimePicker = () => {
  const [date, setDate] = useState<Date | undefined>(undefined);
  const [time, setTime] = useState<Date | undefined>(undefined);
  const [mode, setMode] = useState<AndroidMode>('date');
  const [show, setShow] = useState(false);

  const onChange = (_event: Event, selectedDate: Date | undefined) => {
    const currentDate = selectedDate;
    setShow(false);
    if (currentDate) {
      mode === 'date' ? setDate(currentDate) : setTime(currentDate);
    }
  };

  const showMode = (currentMode: AndroidMode) => {
    setShow(true);
    setMode(currentMode);
  };

  const showDatepicker = () => {
    showMode('date');
  };

  const showTimepicker = () => {
    showMode('time');
  };

  return (
    <View>
      <Input
        placeholder='Due Date'
        value={date?.toLocaleDateString()}
        onPressIn={showDatepicker}
      />
      <Input
        placeholder='Due Time'
        disabled={!date}
        onPressIn={showTimepicker}
        value={time ? `${time.getHours()}:${time.getMinutes()}` : undefined}
      />
      {show && (
        <DateTimePicker
          testID="dateTimePicker"
          value={date ?? new Date()}
          mode={mode}
          onChange={onChange}
        />
      )}
    </View>
  );
}
