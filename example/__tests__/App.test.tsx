/**
 * @format
 */

import React from 'react';
import ReactTestRenderer from 'react-test-renderer';
import App from '../App';

// The native module does not exist under jest: every method resolves to an empty object, and
// login has succeeded.
jest.mock('../../src/NativeUpshot', () => ({
  __esModule: true,
  default: new Proxy(
    {},
    { get: (_, method) => () => Promise.resolve(method === 'isAuthenticated' ? true : {}) }
  ),
}));

jest.mock('react-native-safe-area-context', () => {
  const mock = jest.requireActual('react-native-safe-area-context/jest/mock').default;
  return { ...mock, SafeAreaView: jest.requireActual('react-native').View };
});

const screens = ['Smoke Test', 'UserInfo', 'User Details', 'Events', 'Rewards', 'Event Log'];

test('opens every screen from the menu and goes back', async () => {
  let app!: ReactTestRenderer.ReactTestRenderer;
  await ReactTestRenderer.act(async () => {
    app = ReactTestRenderer.create(<App />);
  });
  const press = (testID: string) =>
    ReactTestRenderer.act(async () => {
      app.root.find((n) => n.props.testID === testID && n.props.onPress).props.onPress();
    });

  for (const screen of screens) {
    await press(screen);
    expect(app.root.findAll((n) => n.props.testID === 'Back').length).toBeGreaterThan(0);
    await press('Back');
    expect(app.root.findAll((n) => n.props.testID === 'Back')).toHaveLength(0);
  }
  await ReactTestRenderer.act(async () => app.unmount());
});
