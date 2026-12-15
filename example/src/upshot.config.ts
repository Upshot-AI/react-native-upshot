import type { UpshotInitOptionsConfig } from 'react-native-upshotsdk';

/**
 * Put your own credentials in src/upshot.config.local.ts (gitignored):
 *
 *   export default { bkApplicationID: '...', bkApplicationOwnerID: '...' };
 */
let local: Partial<UpshotInitOptionsConfig> = {};
try {
  local = require('./upshot.config.local').default;
} catch {
  // No local credentials; authentication will fail but every call can still be exercised.
}

const config: UpshotInitOptionsConfig = {
  bkApplicationID: '',
  bkApplicationOwnerID: '',
  appuid: 'rn-example-user',
  bkExceptionHandler: true,
  ...local,
};

export default config;
