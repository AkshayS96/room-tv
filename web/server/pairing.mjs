import QRCode from './vendor/qrcode/core/qrcode.js';

export function pairingDetails(origin, code) {
  const url = new URL('/pair', origin);
  url.searchParams.set('code', code);
  const qr = QRCode.create(url.toString(), { errorCorrectionLevel: 'M' });
  return { pairingUrl: url.toString(), qr: { size: qr.modules.size, modules: Array.from(qr.modules.data).join('') } };
}
