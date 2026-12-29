import React, { useState } from 'react';
import { ScrollView, View } from 'react-native';
import Upshot, { UpshotActivityType } from 'react-native-upshotsdk';
import { addLog } from '../log';
import type { ScreenName } from '../navigation';
import { Button, Field, Row, SectionTitle, callApi, styles, usePrompt } from '../ui';
import upshotConfig from '../upshot.config';

/** Same order and names as the iOS Sample's menu, plus Scratch Card. */
const ACTIONS: Array<[string, number]> = [
  ['Survey', UpshotActivityType.survey],
  ['Ratings', UpshotActivityType.rating],
  ['Opinion Poll', UpshotActivityType.opinionPoll],
  ['Tutorial', UpshotActivityType.tutorials],
  ['IAM', UpshotActivityType.inAppMessage],
  ['Badge', UpshotActivityType.badges],
  ['Screen Tip', UpshotActivityType.screenTips],
  ['Trivia', UpshotActivityType.trivia],
  ['CustomActions', UpshotActivityType.webComponent],
  ['Mini Games', UpshotActivityType.miniGame],
  ['Scratch Card', UpshotActivityType.scratchCard],
  ['Random', UpshotActivityType.any],
];

const count = (value: unknown) => (Array.isArray(value) ? value.length : 0);

export default function HomeScreen({ open }: { open: (screen: ScreenName) => void }) {
  const [tag, setTag] = useState('');
  const prompt = usePrompt();

  const show = (name: string, type: number) => {
    addLog(true, `showActivity ${name} (type ${type}, tag "${tag.trim()}")`);
    Upshot.showActivityWithType(type, tag.trim());
  };

  const promptNotifications = () => {
    const fetch = (loadMore: boolean) => (values: string[]) => {
      const [limit, days, filter, search] = values;
      callApi(
        'getNotificationList',
        () =>
          Upshot.getNotificationList({
            limit: Number(limit) || 10,
            fromLastDays: Number(days) || 30,
            filter: (filter || undefined) as 'all' | 'read' | 'unread' | undefined,
            search: search || undefined,
            loadMore,
          }),
        (list) => `notifications: ${count(list)}`
      );
    };
    prompt({
      title: 'getNotificationList',
      message: 'Leave filter/search empty to omit them',
      fields: [
        { placeholder: 'limit (default 10)', keyboardType: 'number-pad' },
        { placeholder: 'days (default 30)', keyboardType: 'number-pad' },
        { placeholder: 'filter: all / read / unread' },
        { placeholder: 'search text' },
      ],
      actions: [
        { title: 'Fetch', onPress: fetch(false) },
        { title: 'Load More', onPress: fetch(true) },
      ],
    });
  };

  const promptLocation = () =>
    prompt({
      title: 'Location',
      message: 'Provide Latitude and Longitude Values',
      fields: [
        { placeholder: 'Enter Lat', keyboardType: 'numbers-and-punctuation' },
        { placeholder: 'Enter Longitude', keyboardType: 'numbers-and-punctuation' },
      ],
      actions: [
        {
          title: 'OK',
          onPress: ([lat, lng]) => {
            const valid = lat && lng && !isNaN(Number(lat)) && !isNaN(Number(lng));
            addLog(Boolean(valid), `createLocationEvent(${lat}, ${lng})`);
            if (valid) {
              Upshot.createLocationEvent(Number(lat), Number(lng));
            }
          },
        },
      ],
    });

  return (
    <View style={styles.flex}>
      <View style={styles.top}>
        <Button title="Smoke Test" onPress={() => open('Smoke Test')} />
        <Field placeholder="Tag for the actions below (optional)" value={tag} onChange={setTag} />
      </View>
      <ScrollView style={styles.flex} testID="menu" keyboardShouldPersistTaps="handled">
        <SectionTitle>ACTIONS</SectionTitle>
        {ACTIONS.map(([name, type]) => (
          <Row key={name} title={name} onPress={() => show(name, type)} />
        ))}

        <SectionTitle>USER AND EVENTS</SectionTitle>
        <Row title="UserInfo" onPress={() => open('UserInfo')} />
        <Row title="User Details" onPress={() => open('User Details')} />
        <Row title="Events" onPress={() => open('Events')} />
        <Row title="Location Event" onPress={promptLocation} />
        <Row title="Rewards" onPress={() => open('Rewards')} />

        <SectionTitle>SDK SCREENS</SectionTitle>
        <Row title="Funzone Screen" onPress={() => Upshot.showFunzoneScreen()} />
        <Row title="User Badges Screen" onPress={() => Upshot.showUserBadgesScreen()} />
        <Row title="Notification List Screen" onPress={() => Upshot.showNotificationListScreen()} />

        <SectionTitle>APIS</SectionTitle>
        <Row title="getNotificationList (filter/search)" onPress={promptNotifications} />
        <Row
          title="getUserBadges"
          onPress={() =>
            callApi('getUserBadges', () => Upshot.getUserBadges(), (badges) => {
              const data = badges.data as { active_list?: unknown; inactive_list?: unknown } | undefined;
              return `active: ${count(data?.active_list)}, inactive: ${count(data?.inactive_list)}`;
            })
          }
        />
        <Row
          title="fetchInboxInfo"
          onPress={() =>
            callApi('fetchInboxInfo', () => Upshot.fetchInboxInfo(), (inbox) => `campaigns: ${count(inbox.data)}`)
          }
        />
        <Row title="getStreaksData" onPress={() => callApi('getStreaksData', () => Upshot.getStreaksData())} />
        <Row title="Register for push" onPress={() => Upshot.registerForPush()} />
        <Row title="Remove tutorials" onPress={() => Upshot.removeTutorials()} />

        <SectionTitle>SESSION</SectionTitle>
        <Row title="Event Log" onPress={() => open('Event Log')} />
        <Row title="Terminate" onPress={() => Upshot.terminate()} />
        <Row title="Re-initialise" onPress={() => Upshot.initializeUpshotUsingOptions(upshotConfig)} />
        <Row
          title="Reset"
          onPress={() => {
            Upshot.resetData();
            addLog(true, 'resetData: tap Re-initialise to start again');
          }}
        />
      </ScrollView>
    </View>
  );
}
