module.exports = {
  preset: '@react-native/jest-preset',
  // Same resolution as metro.config.js: the plugin's sources, with this app's react packages.
  moduleNameMapper: {
    '^react-native-upshotsdk$': '<rootDir>/../src/index.ts',
    '^(react|react-native)$': '<rootDir>/node_modules/$1',
  },
};
