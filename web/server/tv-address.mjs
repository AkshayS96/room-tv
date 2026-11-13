/** Only navigate to a TV's private IPv4 or Room Bonjour HTTP editor, never arbitrary input. */
export function tvAddress(input) {
  if (typeof input !== 'string' || input.length > 256) throw new Error('Enter the address shown in Room Studio on the TV.');
  const text = input.trim();
  let url; try { url = new URL(text.includes('://') ? text : `http://${text}`); } catch { throw new Error('Enter the TV address, such as 192.168.1.50:4317.'); }
  const parts = url.hostname.split('.').map(Number);
  const privateIP = /^\d+\.\d+\.\d+\.\d+$/.test(url.hostname) && parts.length===4 && parts.every(n=>Number.isInteger(n)&&n>=0&&n<=255) && (parts[0]===10 || parts[0]===192&&parts[1]===168 || parts[0]===172&&parts[1]>=16&&parts[1]<=31);
  const roomName=/^room(?:-[1-9][0-9]?)?\.local$/.test(url.hostname);
  if (url.protocol!=='http:' || !(privateIP||roomName) || url.username || url.password || url.pathname!=='/' || url.search || url.hash) throw new Error('Use the local Room address shown on your TV.');
  if (!url.port) url.port='4317';
  return url.origin;
}
