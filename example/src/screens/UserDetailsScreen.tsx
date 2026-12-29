import React, { useCallback, useEffect, useState } from 'react';
import { Alert, StyleSheet, Switch, Text, View } from 'react-native';
import Upshot from 'react-native-upshotsdk';
import type { JsonObject } from 'react-native-upshotsdk';
import { addLog } from '../log';
import { Button, Form, styles } from '../ui';

const OPTIONS = [
  ['Email OPT', 'email_opt'],
  ['SMS OPT', 'sms_opt'],
  ['PUSH OPT', 'push_opt'],
  ['Data Opt', 'data_opt'],
  ['IP OPT', 'ip_opt'],
  ['Processing OPT', 'processing_opt'],
] as const;

export default function UserDetailsScreen() {
  const [details, setDetails] = useState<JsonObject>({});

  const refresh = useCallback(async () => setDetails(await Upshot.getUserDetails()), []);
  useEffect(() => {
    refresh();
  }, [refresh]);

  const setOption = async (label: string, key: string, on: boolean) => {
    setDetails((old) => ({ ...old, [key]: on ? 1 : 0 }));
    const ok = await Upshot.setUserProfile({ [key]: on ? 1 : 0 });
    addLog(ok, `${label} ${on ? 'on' : 'off'}`);
    refresh();
  };

  const disable = () =>
    Alert.alert('Disable Account', "This disables the current user and deletes their data.", [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Disable',
        style: 'destructive',
        onPress: async () => {
          addLog(await Upshot.disableUser(), 'disableUser');
          refresh();
        },
      },
    ]);

  return (
    <Form>
      {OPTIONS.map(([label, key]) => (
        <View key={key} style={local.option}>
          <Text style={styles.rowText}>{label}</Text>
          <Switch
            testID={label}
            value={Number(details[key] ?? 0) === 1}
            onValueChange={(on) => setOption(label, key, on)}
          />
        </View>
      ))}
      <Button title="Refresh" onPress={refresh} />
      <Button title="Disable Account" danger onPress={disable} />
      <Text testID="userDetails" selectable style={styles.mono}>
        {Object.keys(details).length ? JSON.stringify(details, null, 2) : 'NoData'}
      </Text>
    </Form>
  );
}

const local = StyleSheet.create({
  option: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
});
