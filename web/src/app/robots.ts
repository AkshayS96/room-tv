import type {MetadataRoute} from 'next';
import {publicOrigin} from '../public-site';
export default function robots(): MetadataRoute.Robots {
  return {rules:{userAgent:'*',allow:'/',disallow:['/api/','/downloads/','/simulator']},sitemap:`${publicOrigin}/sitemap.xml`};
}
