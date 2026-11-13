import type { Metadata } from 'next';
import PublicAnalytics from '../public-analytics';
import site from '../../site.json';
import './globals.css';

export const metadata: Metadata = {
  metadataBase: new URL(site.origin),
  alternates: {canonical:'/'},
  referrer: 'no-referrer',
  title: 'Room. Your TV, made yours.',
  description: 'A quieter home for your TV. Connect your launcher, choose a theme, and make it yours from your browser.',
  icons: {
    icon: [{url:'/favicon.svg?v=1',type:'image/svg+xml'}, {url:'/favicon.ico?v=1',sizes:'16x16 32x32 48x48',type:'image/x-icon'}],
    apple: [{url:'/apple-touch-icon.png?v=1',sizes:'180x180',type:'image/png'}],
  },
};
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en"><body>{children}<PublicAnalytics/></body></html>;
}
