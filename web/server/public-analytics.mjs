import {publicAnalyticsPaths} from './public-pages.mjs';
/** Keep public page counts separate from local TV addresses, settings and custom events.
 * @param {{type:'pageview'|'event',url:string}} event
 * @param {string} origin
 */
export function publicAnalyticsEvent(event,origin) {
  try {
    const url=new URL(event.url);
    if(event.type!=='pageview'||url.origin!==origin||!publicAnalyticsPaths.has(url.pathname))return null;
    return {type:event.type,url:url.origin+url.pathname};
  }catch{return null;}
}
