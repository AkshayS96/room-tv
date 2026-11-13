'use client';
import {Analytics} from '@vercel/analytics/next';
import site from '../site.json';
import {publicAnalyticsEvent} from '../server/public-analytics.mjs';

export default function PublicAnalytics(){
  return <Analytics beforeSend={event=>publicAnalyticsEvent(event,site.origin)}/>;
}
