import React, { useState } from 'react';
import { Alert, Text } from 'react-native';
import type { KeyboardTypeOptions } from 'react-native';
import Upshot, { UpshotGender, UpshotMaritalStatus } from 'react-native-upshotsdk';
import type { UpshotUserProfile } from 'react-native-upshotsdk';
import { addLog } from '../log';
import { Button, Field, Form, Segments, styles } from '../ui';

type Item = [key: string, label: string, keyboard?: KeyboardTypeOptions];

const PROFILE: Item[] = [
  ['firstName', 'First Name'],
  ['middleName', 'Middle Name'],
  ['lastName', 'Last Name'],
  ['userName', 'User Name'],
  ['email', 'Email', 'email-address'],
  ['phone', 'Phone', 'phone-pad'],
  ['language', 'Language'],
  ['qualification', 'Qualification'],
  ['localeCode', 'Locale Code'],
  ['occupation', 'Occupation'],
  ['age', 'Age', 'number-pad'],
  ['day', 'Birth Day', 'number-pad'],
  ['month', 'Birth Month', 'number-pad'],
  ['year', 'Birth Year', 'number-pad'],
];

const EXTERNAL_IDS: Item[] = [
  ['facebookID', 'FacebookId'],
  ['googleplusID', 'Google Plus ID'],
  ['twitterID', 'Twitter Id'],
  ['linkedinID', 'LinkedIn Id'],
  ['foursquareID', 'Foursquare Id'],
  ['enterpriseUID', 'EnterpriseUID'],
  ['advertisingID', 'AdvertisingID'],
  ['instagramID', 'InstagramID'],
  ['pinterest', 'pinterest'],
];

const NUMBERS = ['age', 'day', 'month', 'year'];

const GENDER = [
  ['NA', undefined],
  ['M', UpshotGender.male],
  ['F', UpshotGender.female],
  ['O', UpshotGender.other],
  ['Reset', UpshotGender.reset],
] as const;

const MARITAL = [
  ['NA', undefined],
  ['S', UpshotMaritalStatus.single],
  ['E', UpshotMaritalStatus.engaged],
  ['M', UpshotMaritalStatus.married],
  ['W', UpshotMaritalStatus.widow],
  ['D', UpshotMaritalStatus.divorced],
  ['Reset', UpshotMaritalStatus.reset],
] as const;

async function update(title: string, profile: UpshotUserProfile) {
  const ok = await Upshot.setUserProfile(profile);
  addLog(ok, `${title} ${JSON.stringify(profile)}`);
  Alert.alert(title, `Userinfo Status ${ok ? 1 : 0}`);
}

export default function UserInfoScreen() {
  const [form, setForm] = useState<Record<string, string>>({});
  const [gender, setGender] = useState<number | undefined>();
  const [marital, setMarital] = useState<number | undefined>();

  const field = ([key, label, keyboard]: Item) => (
    <Field
      key={key}
      label={label}
      placeholder={`Enter ${label}`}
      keyboardType={keyboard}
      value={form[key] ?? ''}
      onChange={(value) => setForm((old) => ({ ...old, [key]: value }))}
    />
  );

  const submit = () => {
    const profile: UpshotUserProfile = {};
    [['appuID', 'Appuid'] as Item, ...PROFILE, ...EXTERNAL_IDS].forEach(([key]) => {
      const value = form[key]?.trim();
      if (value) {
        profile[key] = NUMBERS.includes(key) ? Number(value) || 0 : value;
      }
    });
    if (gender !== undefined) {
      profile.gender = gender;
    }
    if (marital !== undefined) {
      profile.maritalStatus = marital;
    }
    // Other attributes: 1 and 2 are strings, 3 and 4 numbers, as in the iOS Sample.
    [1, 2, 3, 4].forEach((n) => {
      const key = form[`customKey${n}`]?.trim();
      const value = form[`customValue${n}`]?.trim();
      if (key && value) {
        profile[key] = n < 3 ? value : Number(value) || 0;
      }
    });
    if (Object.keys(profile).length === 0) {
      Alert.alert('UserInfo', 'Nothing to submit');
      return;
    }
    update('UserInfo', profile);
  };

  return (
    <Form>
      {field(['appuID', 'Appuid'])}
      <Button
        title="Login"
        disabled={!form.appuID?.trim()}
        onPress={() => update('Login', { appuID: form.appuID.trim() })}
      />
      <Button title="Logout" danger onPress={() => update('Logout', { appuID: '' })} />
      {PROFILE.map(field)}
      <Segments label="Gender" options={GENDER} value={gender} onChange={setGender} />
      <Segments label="Marital Status" options={MARITAL} value={marital} onChange={setMarital} />
      <Text style={styles.promptTitle}>External Id's</Text>
      {EXTERNAL_IDS.map(field)}
      <Text style={styles.promptTitle}>Other Attributes</Text>
      {[1, 2, 3, 4].map((n) => [
        field([`customKey${n}`, `Custom Key${n}`]),
        field([`customValue${n}`, `Custom Value${n}`, n < 3 ? 'default' : 'numeric']),
      ])}
      <Button title="SUBMIT" onPress={submit} />
    </Form>
  );
}
