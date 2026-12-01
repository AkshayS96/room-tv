import type {MetadataRoute} from 'next';
import {publicPages} from '../../server/public-pages.mjs';
import {publicOrigin} from '../public-site';
export default function sitemap(): MetadataRoute.Sitemap {
  return publicPages.map(page=>({url:new URL(page.path,publicOrigin).href}));
}
