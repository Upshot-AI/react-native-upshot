import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  Pressable,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import Upshot, {
  UpshotActivityType,
  UpshotEvents,
  UpshotGender,
  UpshotRewardHistory,
} from 'react-native-upshotsdk';
import type { UpshotEventName } from 'react-native-upshotsdk';
import upshotConfig from './src/upshot.config';

type LogEntry = { id: number; ok: boolean; text: string };

const short = (value: unknown) => {
  const text = typeof value === 'string' ? value : JSON.stringify(value);
  return text && text.length > 300 ? `${text.slice(0, 300)}…` : String(text);
};

function App(): React.JSX.Element {
  const [log, setLog] = useState<LogEntry[]>([]);
  const counter = useRef(0);

  const add = useCallback((ok: boolean, text: string) => {
    console.log(`[UPSHOT] ${ok ? 'OK  ' : 'FAIL'} ${text}`);
    counter.current += 1;
    const entry = { id: counter.current, ok, text };
    setLog((prev) => [entry, ...prev].slice(0, 200));
  }, []);

  const check = useCallback(
    async (name: string, call: () => Promise<unknown> | unknown) => {
      try {
        const result = await call();
        add(true, `${name} → ${short(result)}`);
      } catch (error) {
        add(false, `${name} → ${error instanceof Error ? error.message : String(error)}`);
      }
    },
    [add]
  );

  useEffect(() => {
    const names = Object.values(UpshotEvents) as UpshotEventName[];
    const subscriptions = names.map((name) =>
      Upshot.addListener(name, (event: unknown) => add(true, `event ${name} ${short(event)}`))
    );
    Upshot.initializeUpshotUsingOptions(upshotConfig);
    return () => subscriptions.forEach((s) => s?.remove());
  }, [add]);

  const runAll = useCallback(async () => {
    add(true, '--- run all ---');
    await check('isAuthenticated', () => Upshot.isAuthenticated());
    await check('getSDKVersion', () => Upshot.getSDKVersion());
    await check('getUserId', () => Upshot.getUserId());
    await check('setDispatchInterval(30)', () => Upshot.setDispatchInterval(30));
    await check('setSessionTimeout(60000)', () => Upshot.setSessionTimeout(60000));
    await check('createPageViewEvent', () => Upshot.createPageViewEvent('SmokeTestScreen'));
    const eventId = await Upshot.createCustomEvent('rn_smoke_timed', { step: 1 }, true);
    add(eventId != null, `createCustomEvent(timed) → ${eventId}`);
    if (eventId) {
      await check('setValueAndClose', () =>
        Upshot.setValueAndClose({ closed: true, price: 9.99 }, eventId)
      );
    }
    await check('createCustomEvent(nested)', () =>
      Upshot.createCustomEvent('rn_smoke', { sku: 'A1', price: 9.99, qty: 2, tags: ['x', 'y'] }, false)
    );
    await check('setLocation', () =>
      Upshot.setLocation(17.385044, 78.486671, 'Hyderabad', 'Telangana', 'India')
    );
    await check('createLocationEvent', () => Upshot.createLocationEvent(17.385044, 78.486671));
    await check('createAttributionEvent', () =>
      Upshot.createAttributionEvent({
        attributionSource: 'rn-example',
        utm_source: 'smoke',
        utm_medium: 'test',
        utm_campaign: 'v1',
      })
    );
    await check('setUserProfile', () =>
      Upshot.setUserProfile({
        firstName: 'RN',
        lastName: 'Smoke',
        age: 30,
        gender: UpshotGender.reset,
        email_opt: 0,
        plan: 'gold',
        score: 9.99,
        verified: true,
      })
    );
    await check('getUserDetails', () => Upshot.getUserDetails());
    await check('dispatchEventsWithTimedEvents', () => Upshot.dispatchEventsWithTimedEvents(true));
    await check('getUserBadges', () => Upshot.getUserBadges());
    await check('fetchInboxInfo', () => Upshot.fetchInboxInfo());
    await check('getNotificationList', () =>
      Upshot.getNotificationList({ limit: 5, filter: 'all' })
    );
    await check('getUnreadNotificationsCount', () => Upshot.getUnreadNotificationsCount(3, 30));
    await check('updateNotificationReadStatus', () =>
      Upshot.updateNotificationReadStatus('rn-smoke-unknown-id')
    );
    await check('getStreaksData', () => Upshot.getStreaksData());
    await check('getRewardsList', () => Upshot.getRewardsList());
    await check('getRewardHistoryForProgram', () =>
      Upshot.getRewardHistoryForProgram('rn-smoke-program', UpshotRewardHistory.entire)
    );
    await check('getRewardRulesForProgram', () =>
      Upshot.getRewardRulesForProgram('rn-smoke-program')
    );
    await check('getPushClickPayload', () => Upshot.getPushClickPayload());
    // Legacy callback signature still works.
    await new Promise<void>((resolve) =>
      Upshot.getUserId((userId: string) => {
        add(typeof userId === 'string', `legacy getUserId(callback) → ${userId}`);
        resolve();
      })
    );
    add(true, '--- run all done ---');
  }, [add, check]);

  // Run the suite once, as soon as the first authentication result arrives.
  useEffect(() => {
    let ran = false;
    const subscription = Upshot.addListener(UpshotEvents.AuthStatus, () => {
      if (!ran) {
        ran = true;
        runAll();
      }
    });
    return () => subscription?.remove();
  }, [runAll]);

  const buttons: Array<[string, () => void]> = [
    ['Run all data APIs', runAll],
    ['showActivity (any)', () => Upshot.showActivityWithType(UpshotActivityType.any, '')],
    ['showActivity (scratch card)', () => Upshot.showActivityWithType(UpshotActivityType.scratchCard, '')],
    ['Badges screen', () => Upshot.showUserBadgesScreen()],
    ['Notification list screen', () => Upshot.showNotificationListScreen()],
    ['Fun Zone screen', () => Upshot.showFunzoneScreen()],
    ['Register for push', () => Upshot.registerForPush()],
    ['Remove tutorials', () => Upshot.removeTutorials()],
    ['Terminate', () => Upshot.terminate()],
    ['Re-initialise', () => Upshot.initializeUpshotUsingOptions(upshotConfig)],
    ['Clear log', () => setLog([])],
  ];

  return (
    <SafeAreaProvider>
      <StatusBar barStyle="dark-content" />
      <SafeAreaView style={styles.container}>
        <Text style={styles.title}>Upshot smoke test</Text>
        <View style={styles.buttons}>
          {buttons.map(([label, onPress]) => (
            <Pressable key={label} style={styles.button} onPress={onPress} testID={label}>
              <Text style={styles.buttonText}>{label}</Text>
            </Pressable>
          ))}
        </View>
        <ScrollView style={styles.log}>
          {log.map((entry) => (
            <Text key={entry.id} style={[styles.logLine, !entry.ok && styles.fail]}>
              {entry.ok ? '✓' : '✗'} {entry.text}
            </Text>
          ))}
        </ScrollView>
      </SafeAreaView>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#fff', paddingHorizontal: 12 },
  title: { fontSize: 20, fontWeight: '600', marginVertical: 8 },
  buttons: { flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
  button: { backgroundColor: '#1f6feb', borderRadius: 6, paddingHorizontal: 10, paddingVertical: 6 },
  buttonText: { color: '#fff', fontSize: 13 },
  log: { flex: 1, marginTop: 10 },
  logLine: { fontSize: 11, fontFamily: 'Menlo', marginBottom: 4, color: '#1a1a1a' },
  fail: { color: '#c62828' },
});

export default App;
