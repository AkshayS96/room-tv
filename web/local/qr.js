import QRCode from '../server/vendor/qrcode/core/qrcode.js';
window.RoomQR = url => {
  const qr = QRCode.create(url, { errorCorrectionLevel: 'M' });
  const size = qr.modules.size;
  let cells = '';
  for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) if (qr.modules.data[y * size + x]) cells += `M${x + 4},${y + 4}h1v1h-1z`;
  document.getElementById('qr').innerHTML = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${size + 8} ${size + 8}" width="100%" role="img" aria-label="Pair this TV"><rect width="100%" height="100%" fill="white"/><path d="${cells}" fill="black"/></svg>`;
};
