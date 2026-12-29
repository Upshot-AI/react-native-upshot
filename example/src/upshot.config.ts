import type { UpshotInitOptionsConfig } from 'react-native-upshotsdk';

/**
 * Put your own credentials in src/upshot.config.local.ts (gitignored):
 *
 *   export default { bkApplicationID: '...', bkApplicationOwnerID: '...' };
 *
 * Add `appuid` for Lite app IDs only. For any other app, set it on the UserInfo screen.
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
  bkExceptionHandler: true,
  ...local,
};

export default config;
