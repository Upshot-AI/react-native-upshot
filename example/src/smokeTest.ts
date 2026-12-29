import Upshot, { UpshotGender, UpshotRewardHistory } from 'react-native-upshotsdk';
import { addLog, short } from './log';

const LOGIN_WAIT_SECONDS = 20;

async function check(name: string, call: () => Promise<unknown> | unknown) {
  try {
    addLog(true, `${name} → ${short(await call())}`);
    return true;
  } catch (error) {
    addLog(false, `${name} → ${error instanceof Error ? error.message : String(error)}`);
    return false;
  }
}

/**
 * Calls every data API once and logs the result. It sends real events and overwrites profile
 * fields (name, age, plan…) of the current user, so it only runs when asked to.
 */
export async function runSmokeTest(): Promise<{ passed: number; failed: number }> {
  const results: boolean[] = [];
  const run = async (name: string, call: () => Promise<unknown> | unknown) => {
    results.push(await check(name, call));
  };

  addLog(true, '--- smoke test ---');
  await run('isAuthenticated', async () => {
    // Login may still be in progress when the screen opens.
    for (let i = 0; i < LOGIN_WAIT_SECONDS * 2; i++) {
      if ((await Upshot.isAuthenticated()) === true) {
        return true;
      }
      await new Promise<void>((resolve) => setTimeout(() => resolve(), 500));
    }
    throw new Error(`not logged in after ${LOGIN_WAIT_SECONDS} s`);
  });
  await run('getSDKVersion', () => Upshot.getSDKVersion());
  await run('getUserId', () => Upshot.getUserId());
  await run('setDispatchInterval(30)', () => Upshot.setDispatchInterval(30));
  await run('setSessionTimeout(60000)', () => Upshot.setSessionTimeout(60000));
  await run('createPageViewEvent', () => Upshot.createPageViewEvent('SmokeTestScreen'));
  await run('createCustomEvent(timed) + setValueAndClose', async () => {
    const eventId = await Upshot.createCustomEvent('rn_smoke_timed', { step: 1 }, true);
    if (!eventId) {
      throw new Error('no event id');
    }
    Upshot.setValueAndClose({ closed: true, price: 9.99 }, eventId);
    return eventId;
  });
  await run('createCustomEvent(nested)', () =>
    Upshot.createCustomEvent('rn_smoke', { sku: 'A1', price: 9.99, qty: 2, tags: ['x', 'y'] }, false)
  );
  await run('setLocation', () =>
    Upshot.setLocation(17.385044, 78.486671, 'Hyderabad', 'Telangana', 'India')
  );
  await run('createLocationEvent', () => Upshot.createLocationEvent(17.385044, 78.486671));
  await run('createAttributionEvent', () =>
    Upshot.createAttributionEvent({
      attributionSource: 'rn-example',
      utm_source: 'smoke',
      utm_medium: 'test',
      utm_campaign: 'v1',
    })
  );
  await run('setUserProfile', () =>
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
  await run('getUserDetails', () => Upshot.getUserDetails());
  await run('dispatchEventsWithTimedEvents', () => Upshot.dispatchEventsWithTimedEvents(true));
  await run('getUserBadges', () => Upshot.getUserBadges());
  await run('fetchInboxInfo', () => Upshot.fetchInboxInfo());
  await run('getNotificationList', () => Upshot.getNotificationList({ limit: 5, filter: 'all' }));
  await run('getUnreadNotificationsCount', () => Upshot.getUnreadNotificationsCount(3, 30));
  await run('updateNotificationReadStatus', () =>
    Upshot.updateNotificationReadStatus('rn-smoke-unknown-id')
  );
  await run('getStreaksData', () => Upshot.getStreaksData());
  await run('getRewardsList', () => Upshot.getRewardsList());
  await run('getRewardHistoryForProgram', () =>
    Upshot.getRewardHistoryForProgram('rn-smoke-program', UpshotRewardHistory.entire)
  );
  await run('getRewardRulesForProgram', () => Upshot.getRewardRulesForProgram('rn-smoke-program'));
  await run('getPushClickPayload', () => Upshot.getPushClickPayload());
  // Legacy callback signature still works.
  await run(
    'legacy getUserId(callback)',
    () => new Promise((resolve) => Upshot.getUserId((userId: string) => resolve(userId)))
  );

  const passed = results.filter(Boolean).length;
  const failed = results.length - passed;
  addLog(failed === 0, `--- smoke test done: ${passed} passed, ${failed} failed ---`);
  return { passed, failed };
}
