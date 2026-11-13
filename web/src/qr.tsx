export interface QRMatrix { size: number; modules: string }
export default function PairingQR({ qr }: { qr: QRMatrix }) {
  const path = [...qr.modules].map((value, i) => value === '1' ? `M${i % qr.size + 4},${Math.floor(i / qr.size) + 4}h1v1h-1z` : '').join('');
  return <svg className="pair-qr" role="img" aria-label="Scan this QR code with your phone to connect this TV" viewBox={`0 0 ${qr.size + 8} ${qr.size + 8}`} shapeRendering="crispEdges"><rect width="100%" height="100%" fill="white" /><path d={path} fill="black" /></svg>;
}
