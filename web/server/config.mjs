import { validateThemePack } from './themes.mjs';
import { DNS_PROFILES, validDnsHostname } from './privacy.mjs';

export const THEMES = {
  midnight: { name: 'Midnight', colors: ['#101c2c', '#14283c', '#080f19'] },
  aurora: { name: 'Aurora', colors: ['#103c3d', '#16394b', '#0b1728'] },
  dusk: { name: 'Dusk', colors: ['#573b4b', '#34324d', '#16182d'] },
  forest: { name: 'Forest', colors: ['#243b32', '#172c26', '#0c1916'] },
};
export const DEFAULT_CONFIG = {
  theme: 'midnight', greeting: '', showGreeting: true, showClock: true,
  showDate: true, showStats: false, clockFormat: '12', columns: 5,
  reducedMotion: false, dockApps: [], hiddenApps: [], dnsMode: 'off', dnsHostname: '', themePack: null,
};
const packagePattern = /^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z0-9_]+)+$/;
export function validateConfig(input) {
  if (!input || typeof input !== 'object' || Array.isArray(input)) throw new Error('Choose a valid layout.');
  const config = {};
  for (const [key, fallback] of Object.entries(DEFAULT_CONFIG)) {
    const value = input[key] ?? fallback;
    if (key === 'themePack') { config[key] = value === null ? null : validateThemePack(value); continue; } else if (key === 'dnsMode') {
      if (typeof value !== 'string' || !Object.hasOwn(DNS_PROFILES, value)) throw new Error('Choose a valid DNS protection option.');
    } else if (key === 'dnsHostname') {
      if (typeof value !== 'string' || value !== '' && !validDnsHostname(value)) throw new Error('Use a DNS provider hostname, without https://, a port or a path.');
    } else if (key === 'theme') {
      if (!Object.hasOwn(THEMES, value)) throw new Error('Choose one of the available themes.');
    } else if (key === 'greeting') {
      if (typeof value !== 'string' || value.length > 40 || /[\u0000-\u001f]/.test(value)) throw new Error('Use a name of up to 40 characters.');
    } else if (key === 'clockFormat') {
      if (!['12', '24'].includes(value)) throw new Error('Choose a 12 or 24 hour clock.');
    } else if (key === 'columns') {
      if (![4, 5, 6, 7].includes(value)) throw new Error('Choose between 4 and 7 columns.');
    } else if (Array.isArray(fallback)) {
      if (!Array.isArray(value) || value.length > 100 || value.some(p => typeof p !== 'string' || !packagePattern.test(p)) || new Set(value).size !== value.length) throw new Error('The app list is invalid.');
    } else if (typeof value !== 'boolean') throw new Error('The layout settings are invalid.');
    config[key] = value;
  }
  if (config.dockApps.length > config.columns) throw new Error('Your favourites must fit in one row.');
  if (config.dockApps.some(p => config.hiddenApps.includes(p))) throw new Error('A favourite cannot also be hidden.');
  if (config.dnsMode === 'custom' && !config.dnsHostname) throw new Error('Use your DNS provider hostname.');
  config.dnsHostname = config.dnsHostname.toLowerCase();
  return config;
}
export function validateApps(value) {
  if (!Array.isArray(value) || value.length > 250) throw new Error('The installed app list is invalid.');
  const unique = new Map();
  for (const app of value) {
    if (!app || typeof app.package !== 'string' || !packagePattern.test(app.package) || typeof app.label !== 'string' || app.label.length > 100) throw new Error('The installed app list is invalid.');
    unique.set(app.package, { package: app.package, label: app.label });
  }
  return [...unique.values()];
}
export function launcherConfig(config) {
  return {
    background_color: (config.themePack?.colors || THEMES[config.theme].colors)[0], sky_intensity: 0,
    ambient_glow: config.themePack?.glow || false, dock_opacity: config.themePack?.dockOpacity || 100, wallpaper: false, dock_apps: config.dockApps,
    hidden_apps: config.hiddenApps, columns: config.columns,
    greeting_name: config.greeting, show_greeting: config.showGreeting,
    show_stats: config.showStats, clock_format: config.clockFormat,
    reduced_motion: config.reducedMotion, app_library: false,
    launcher_settings_button: true, always_show_names: true,
    fill_dock: config.dockApps.length === 0,
  };
}
