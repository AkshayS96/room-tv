const hostnamePattern = /^(?=.{1,253}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])?$/i;
export const DNS_PROFILES = {
  off: { name: 'No Room DNS preference', hostname: '' },
  standard: { name: 'Ads & trackers', hostname: 'dns.adguard-dns.com' },
  family: { name: 'Family filtering', hostname: 'family.adguard-dns.com' },
  custom: { name: 'Your own provider', hostname: '' },
};
export function validDnsHostname(value) {
  return typeof value === 'string' && hostnamePattern.test(value);
}
export function requestedDnsHostname(config) {
  return config.dnsMode === 'custom' ? config.dnsHostname : DNS_PROFILES[config.dnsMode]?.hostname || '';
}
// Native observations are independent of the browser's requested configuration.
export function validatePrivacyReport(value) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('The privacy report is invalid.');
  for (const key of ['supported', 'active', 'settingsAvailable']) if (typeof value[key] !== 'boolean') throw new Error('The privacy report is invalid.');
  if (typeof value.hostname !== 'string' || value.hostname !== '' && !validDnsHostname(value.hostname)) throw new Error('The privacy report is invalid.');
  if (!value.supported && (value.active || value.hostname)) throw new Error('The privacy report is invalid.');
  return { supported: value.supported, active: value.active, settingsAvailable: value.settingsAvailable, hostname: value.hostname.toLowerCase() };
}
