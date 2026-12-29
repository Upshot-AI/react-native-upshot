import React, { useCallback, useEffect, useRef, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { clearLog, useLog } from '../log';
import { runSmokeTest } from '../smokeTest';
import { Button, styles } from '../ui';

/** Every SDK event and API result. With `smokeTest`, also runs the smoke test when opened. */
export default function LogScreen({ smokeTest = false }: { smokeTest?: boolean }) {
  const log = useLog();
  const [running, setRunning] = useState(false);
  const [result, setResult] = useState('');
  const started = useRef(false);

  const run = useCallback(async () => {
    setRunning(true);
    setResult('Running…');
    const { passed, failed } = await runSmokeTest();
    setResult(`${passed} passed, ${failed} failed`);
    setRunning(false);
  }, []);

  useEffect(() => {
    if (smokeTest && !started.current) {
      started.current = true;
      run();
    }
  }, [smokeTest, run]);

  return (
    <View style={styles.flex}>
      <View style={styles.top}>
        {smokeTest ? (
          <>
            <Text testID="smokeResult" style={styles.promptTitle}>{result}</Text>
            <Button title="Run again" disabled={running} onPress={run} />
          </>
        ) : null}
        <Button title="Clear log" onPress={clearLog} />
      </View>
      <ScrollView style={styles.flex} contentContainerStyle={styles.form}>
        {log.map((entry) => (
          <Text key={entry.id} selectable style={[styles.mono, !entry.ok && styles.fail]}>
            {entry.ok ? '✓' : '✗'} {entry.text}
          </Text>
        ))}
      </ScrollView>
    </View>
  );
}
