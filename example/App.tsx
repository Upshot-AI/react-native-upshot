import React, { useCallback, useEffect, useState } from 'react';
import { Alert, BackHandler, Pressable, StatusBar, StyleSheet, Text, View } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import Upshot, { UpshotActivityType, UpshotEvents } from 'react-native-upshotsdk';
import type { UpshotEventName } from 'react-native-upshotsdk';
import { addLog, short } from './src/log';
import type { ScreenName } from './src/navigation';
import EventsScreen from './src/screens/EventsScreen';
import HomeScreen from './src/screens/HomeScreen';
import LogScreen from './src/screens/LogScreen';
import RewardsScreen from './src/screens/RewardsScreen';
import UserDetailsScreen from './src/screens/UserDetailsScreen';
import UserInfoScreen from './src/screens/UserInfoScreen';
import { PromptProvider } from './src/ui';
import upshotConfig from './src/upshot.config';

/** Requested once campaigns are loaded, as in the iOS Sample. Finding nothing is normal. */
const LOADED_TAG = 'Upshot_Loaded';

/** Manual test app for the plugin, modelled on the Sample app of the iOS SDK. */
function App(): React.JSX.Element {
  const [screen, setScreen] = useState<ScreenName>('Upshot');
  const [auth, setAuth] = useState('Connecting…');
  const [version, setVersion] = useState('');

  useEffect(() => {
    const names = Object.values(UpshotEvents) as UpshotEventName[];
    const subscriptions = names.map((name) =>
      Upshot.addListener(name, (event: unknown) => addLog(true, `event ${name} ${short(event)}`))
    );
    subscriptions.push(
      Upshot.addListener(UpshotEvents.AuthStatus, ({ status, error }) => {
        setAuth(status ? 'Authenticated' : `Authentication failed: ${error}`);
        Upshot.getSDKVersion().then(setVersion);
      }),
      Upshot.addListener(UpshotEvents.CampaignDetailsLoaded, () =>
        Upshot.showActivityWithType(UpshotActivityType.any, LOADED_TAG)
      ),
      Upshot.addListener(UpshotEvents.DeepLink, (params) =>
        Alert.alert('Deeplink', JSON.stringify(params, null, 2))
      ),
      Upshot.addListener(UpshotEvents.ActivityError, ({ code, error, tag }) => {
        if (tag !== LOADED_TAG) {
          Alert.alert('Activity error', `${error} (${code})`);
        }
      })
    );
    Upshot.initializeUpshotUsingOptions(upshotConfig);
    return () => subscriptions.forEach((s) => s?.remove());
  }, []);

  const goBack = useCallback(() => setScreen('Upshot'), []);
  useEffect(() => {
    if (screen === 'Upshot') {
      return;
    }
    const subscription = BackHandler.addEventListener('hardwareBackPress', () => {
      goBack();
      return true;
    });
    return () => subscription.remove();
  }, [screen, goBack]);

  return (
    <SafeAreaProvider>
      <StatusBar barStyle="dark-content" />
      <SafeAreaView style={styles.container}>
        <PromptProvider>
          <View style={styles.header}>
            {screen === 'Upshot' ? null : (
              <Pressable testID="Back" accessibilityRole="button" onPress={goBack} hitSlop={12}>
                <Text style={styles.back}>‹ Back</Text>
              </Pressable>
            )}
            <View style={styles.titles}>
              <Text style={styles.title}>{screen}</Text>
              <Text testID="authStatus" style={styles.subtitle}>
                {version ? `SDK ${version} · ` : ''}
                {auth}
              </Text>
            </View>
          </View>
          {/* Kept mounted, so the scroll position and tag survive opening a screen. */}
          <View style={screen === 'Upshot' ? styles.body : styles.hidden}>
            <HomeScreen open={setScreen} />
          </View>
          {screen === 'Smoke Test' ? <LogScreen smokeTest /> : null}
          {screen === 'Event Log' ? <LogScreen /> : null}
          {screen === 'UserInfo' ? <UserInfoScreen /> : null}
          {screen === 'User Details' ? <UserDetailsScreen /> : null}
          {screen === 'Events' ? <EventsScreen /> : null}
          {screen === 'Rewards' ? <RewardsScreen /> : null}
        </PromptProvider>
      </SafeAreaView>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#fff' },
  header: { flexDirection: 'row', alignItems: 'center', gap: 14, paddingHorizontal: 16, paddingVertical: 10, borderBottomWidth: 1, borderColor: '#e3e3e3' },
  back: { fontSize: 17, color: '#1f6feb' },
  titles: { flex: 1 },
  title: { fontSize: 20, fontWeight: '700', color: '#1a1a1a' },
  subtitle: { fontSize: 12, color: '#666' },
  body: { flex: 1 },
  hidden: { display: 'none' },
});

export default App;
