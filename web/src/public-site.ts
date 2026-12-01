import type { Metadata } from 'next';
import site from '../site.json';
import { publicPages } from '../server/public-pages.mjs';

export const betaGroup = 'https://groups.google.com/g/room-beta/about';
export const playBeta = 'https://play.google.com/apps/testing/com.room.tv';
export const playStore = 'https://play.google.com/store/apps/details?id=com.room.tv';

export function publicMetadata(path: string): Metadata {
  const page = publicPages.find(page=>page.path===path);
  if (!page) throw new Error(`Unknown public content path: ${path}`);
  return {
    title: page.title, description: page.description,
    alternates: {canonical:path},
    openGraph: {type:'website',siteName:'Room',title:page.title,description:page.description,url:path,images:[{url:'/opengraph-image',width:1200,height:630,alt:"Room, an ad free TV home screen you can customise from your phone"}]},
    twitter: {card:'summary_large_image',title:page.title,description:page.description,images:['/opengraph-image']},
  };
}

export function supportUrl(): string {
  try {
    const url = new URL(process.env.ROOM_SUPPORT_URL || '');
    return url.protocol==='https:'&&!url.username&&!url.password ? url.href : '';
  } catch {return '';}
}

// Only link a repository after it has actually been published and reviewed.
export function sourceUrl(): string {
  try {
    const url = new URL(process.env.ROOM_SOURCE_URL ?? site.repository ?? '');
    return url.protocol==='https:'&&url.hostname==='github.com'&&!url.username&&!url.password&&!url.search&&!url.hash&&/^\/[\w.-]+\/[\w.-]+\/?$/.test(url.pathname) ? url.href : '';
  } catch {return '';}
}

export function betaContact(): string {
  const email=(process.env.ROOM_BETA_CONTACT_EMAIL || '').trim();
  return /^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email) ? email : '';
}

export const publicOrigin = site.origin;
