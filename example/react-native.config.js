const path = require('path');
const pkg = require('../package.json');

// Links the plugin from the repository root instead of node_modules.
module.exports = {
  project: {
    ios: { automaticPodsInstallation: false },
  },
  dependencies: {
    [pkg.name]: {
      root: path.join(__dirname, '..'),
    },
  },
};
