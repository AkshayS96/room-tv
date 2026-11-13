export const DISCOVERY_PORT = 4318;
export function privateAddress(address) {
  if (!/^\d+\.\d+\.\d+\.\d+$/.test(address)) return false;
  const octets = address.split('.').map(Number);
  if (octets.some(n => n > 255 || n < 0)) return false;
  return octets[0] === 10 || octets[0] === 192 && octets[1] === 168 || octets[0] === 172 && octets[1] >= 16 && octets[1] <= 31 || octets[0] === 127;
}
export function discoveryReply(bytes, address, port) {
  if (bytes.length > 512 || !privateAddress(address) || !Number.isInteger(port) || port < 1 || port > 65535) return null;
  try {
    const message = JSON.parse(bytes.toString());
    if (message.type !== 'room-discover-v1' || !/^[a-f0-9]{32}$/.test(message.nonce)) return null;
    return JSON.stringify({ type: 'room-studio-v1', nonce: message.nonce, port, name: 'Room Studio' });
  } catch { return null; }
}
