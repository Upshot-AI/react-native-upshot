import React, { useCallback, useEffect, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import Upshot, { UpshotRewardHistory } from 'react-native-upshotsdk';
import type { JsonObject } from 'react-native-upshotsdk';
import { addLog, short } from '../log';
import { Button, Form, callApi, styles, usePrompt } from '../ui';

export default function RewardsScreen() {
  const [programs, setPrograms] = useState<JsonObject[]>([]);
  const [status, setStatus] = useState('Loading…');
  const prompt = usePrompt();

  const load = useCallback(async () => {
    setStatus('Loading…');
    try {
      const response = await Upshot.getRewardsList();
      const list = Array.isArray(response.data) ? (response.data as JsonObject[]) : [];
      addLog(true, `getRewardsList → ${short(response)}`);
      setPrograms(list);
      setStatus(list.length ? '' : 'No Records Found');
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error);
      addLog(false, `getRewardsList → ${message}`);
      setPrograms([]);
      setStatus(message);
    }
  }, []);
  useEffect(() => {
    load();
  }, [load]);

  const redeem = (id: string) =>
    prompt({
      title: 'Redeem',
      fields: [
        { placeholder: 'Transaction value', keyboardType: 'numeric' },
        { placeholder: 'Redeem value', keyboardType: 'numeric' },
      ],
      actions: [
        {
          title: 'Redeem',
          onPress: ([transaction, value]) =>
            callApi('Redeem Status', () =>
              Upshot.redeemRewardsForProgram(id, Number(transaction) || 0, Number(value) || 0, 'Tag')
            ),
        },
      ],
    });

  return (
    <Form>
      <Button title="Refresh" onPress={load} />
      {status ? <Text style={styles.rowText}>{status}</Text> : null}
      {programs.map((program) => {
        const id = String(program.programId);
        return (
          <View key={id} style={local.card}>
            <Text style={styles.promptTitle}>{String(program.program_name ?? id)}</Text>
            <Text style={styles.label}>
              Balance {String(program.balance ?? 0)} · Earned {String(program.rewards_earned ?? 0)} · Redeemed{' '}
              {String(program.rewards_redeemed ?? 0)} · Expired {String(program.rewards_expired ?? 0)}
            </Text>
            <Button
              title="History"
              onPress={() =>
                callApi('Reward History', () =>
                  Upshot.getRewardHistoryForProgram(id, UpshotRewardHistory.entire)
                )
              }
            />
            <Button
              title="Rules"
              onPress={() => callApi('Reward Rules', () => Upshot.getRewardRulesForProgram(id))}
            />
            <Button title="Redeem" onPress={() => redeem(id)} />
          </View>
        );
      })}
    </Form>
  );
}

const local = StyleSheet.create({
  card: { borderWidth: 1, borderColor: '#d0d0d0', borderRadius: 8, padding: 12, gap: 8 },
});
