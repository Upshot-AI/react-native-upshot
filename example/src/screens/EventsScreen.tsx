import React, { useState } from 'react';
import { Alert, Switch, Text, View } from 'react-native';
import Upshot from 'react-native-upshotsdk';
import type { JsonObject } from 'react-native-upshotsdk';
import { addLog } from '../log';
import { Button, Field, Form, styles } from '../ui';

const report = (name: string, eventId: string | null) => {
  addLog(eventId != null, `event "${name}" → ${eventId}`);
  Alert.alert(name, eventId != null ? 'Created Successfully' : 'Unable to Create Event');
};

export default function EventsScreen() {
  const [page, setPage] = useState('');
  const [name, setName] = useState('');
  const [keys, setKeys] = useState(['', '', '', '']);
  const [values, setValues] = useState(['', '', '', '']);
  const [timed, setTimed] = useState(false);
  const [eventId, setEventId] = useState<string | null>(null);

  const replace = (list: string[], index: number, value: string) =>
    list.map((old, i) => (i === index ? value : old));

  const submitEvent = async () => {
    const params: JsonObject = {};
    keys.forEach((key, i) => {
      if (key.trim() && values[i].trim()) {
        // Values 3 and 4 are numbers, as in the iOS Sample.
        params[key.trim()] = i < 2 ? values[i] : Number(values[i]) || 0;
      }
    });
    const id = await Upshot.createCustomEvent(name.trim(), params, timed);
    setEventId(id);
    report(name.trim(), id);
  };

  return (
    <Form>
      <Text style={styles.promptTitle}>PageView Event</Text>
      <Field placeholder="Enter PageName" value={page} onChange={setPage} />
      <Button
        title="Submit PageName"
        disabled={!page.trim()}
        onPress={async () => report(page.trim(), await Upshot.createPageViewEvent(page.trim()))}
      />
      <Text style={styles.promptTitle}>CustomEvents</Text>
      <Field placeholder="Enter Event Name" value={name} onChange={setName} />
      {keys.map((key, i) => (
        <View key={i} style={styles.field}>
          <Field placeholder={`Enter Key${i + 1}`} value={key} onChange={(v) => setKeys(replace(keys, i, v))} />
          <Field
            placeholder={i < 2 ? `Enter String Value${i + 1}` : `Enter Number Value${i + 1}`}
            keyboardType={i < 2 ? 'default' : 'numeric'}
            value={values[i]}
            onChange={(v) => setValues(replace(values, i, v))}
          />
        </View>
      ))}
      <Text style={styles.label}>Timed event</Text>
      <Switch testID="Timed event" value={timed} onValueChange={setTimed} />
      <Button title="Submit" disabled={!name.trim()} onPress={submitEvent} />
      <Button
        title="Close Event"
        disabled={!eventId}
        onPress={() => {
          if (eventId) {
            Upshot.closeEventForId(eventId);
            addLog(true, `closeEventForId ${eventId}`);
            setEventId(null);
          }
        }}
      />
      <Button
        title="Dispatch events"
        onPress={async () => addLog(await Upshot.dispatchEventsWithTimedEvents(true), 'dispatchEventsWithTimedEvents')}
      />
    </Form>
  );
}
