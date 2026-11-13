import PairTV from '../../pair-tv';
import {redirect} from 'next/navigation';
export const metadata = { title: 'Connect your TV. Room', referrer: 'no-referrer' };
export default function Page() {
  if(process.env.VERCEL || process.env.NODE_ENV==='production')redirect('/#connect');
  return <PairTV />;
}
