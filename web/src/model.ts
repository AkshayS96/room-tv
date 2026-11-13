import {createParentGate} from '../server/parent-gate.mjs';
const unlockParent=createParentGate((handlers:{resolve:()=>void;reject:(error:Error)=>void})=>window.dispatchEvent(new CustomEvent('room-parent-unlock-request',{detail:handlers})));
export type ThemeId = 'midnight' | 'aurora' | 'dusk' | 'forest';
export interface ThemePack { version: 1; id: string; name: string; description: string; colors: [string, string, string]; glow: boolean; dockOpacity: number; wallpaper?: string; wallpapers?: string[]; wallpaperInterval?:number; layout?:'dock'|'grid'|'minimal';font?:'rounded'|'clean'|'serif';dockStyle?:'glass'|'none';iconOnlyHeader?:boolean }
export interface LayoutConfig {
  themePack: ThemePack | null;
  theme: ThemeId; greeting: string; showGreeting: boolean; showClock: boolean;
  showDate: boolean; showStats: boolean; clockFormat: '12' | '24'; columns: number;
  reducedMotion: boolean; dockApps: string[]; hiddenApps: string[];
  dnsMode: 'off' | 'standard' | 'family' | 'custom'; dnsHostname: string;
}
export interface TVApp { package: string; label: string; artwork?: string; onHome?: boolean }
export interface PrivacyReport { supported: boolean; active: boolean; settingsAvailable: boolean; hostname: string }
export interface Device { editorVersion?:number; kids?: {enabled:boolean;apps:string[]}; applyError?: string; focusedApp?: string; id: string; name: string; config: LayoutConfig; revision: number; appliedRevision: number; apps: TVApp[]; lastSeen: number | null; privacy?: PrivacyReport | null; privacySeen?: number | null }
export const defaults: LayoutConfig = { theme: 'midnight', greeting: '', showGreeting: true, showClock: true, showDate: true, showStats: false, clockFormat: '12', columns: 5, reducedMotion: false, dockApps: [], hiddenApps: [], dnsMode: 'off', dnsHostname: '', themePack: null };
export const themes: { id: ThemeId; name: string; description: string; colors: [string, string, string] }[] = [
  { id: 'midnight', name: 'Midnight', description: 'A little space to unwind.', colors: ['#101c2c', '#14283c', '#080f19'] },
  { id: 'aurora', name: 'Aurora', description: 'A softer shade of evening.', colors: ['#103c3d', '#16394b', '#0b1728'] },
  { id: 'dusk', name: 'Dusk', description: 'The last light of the day.', colors: ['#573b4b', '#34324d', '#16182d'] },
  { id: 'forest', name: 'Forest', description: 'Bring a little calm inside.', colors: ['#243b32', '#172c26', '#0c1916'] },
];
export const sampleApps: TVApp[] = [
  { package: 'com.google.android.youtube.tv', label: 'YouTube' },
  { package: 'com.netflix.ninja', label: 'Netflix' },
  { package: 'com.amazon.amazonvideo.livingroom', label: 'Prime Video' },
  { package: 'com.spotify.tv.android', label: 'Spotify' },
  { package: 'com.disney.disneyplus', label: 'Disney+' },
];
export function requestParentAccess(){return unlockParent();}
export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {return request<T>(path,options,false);}
async function request<T>(path:string,options:RequestInit,retried:boolean):Promise<T>{
  const controller=new AbortController();
  let parentToken="";try{parentToken=sessionStorage.getItem("room-parent-token")||"";}catch{}
  const timer=setTimeout(()=>controller.abort(),8000);
  let response: Response;
  try { response = await fetch(`/api${path}`, { ...options, headers: { ...(options.body || options.method && !['GET', 'HEAD'].includes(options.method) ? { 'Content-Type': 'application/json' } : {}), ...(parentToken?{"X-Room-Parent":parentToken}:{}), ...options.headers }, cache: 'no-store', signal:options.signal || controller.signal }); }
  catch { throw new Error('Couldn’t reach the TV. Try again.'); }
  finally { clearTimeout(timer); }
  let data;
  try { data = await response.json(); }
  catch { throw new Error('The connection could not complete that request. Keep Room open on the TV and try again.'); }
  if (response.status === 401 && path !== '/pair') window.dispatchEvent(new Event('room-session-expired'));
  if(response.status===423){window.dispatchEvent(new Event('room-parent-locked'));if(!retried){await unlockParent();if(options.signal?.aborted)throw new Error('');return request<T>(path,options,true);}}
  if (!response.ok) throw new Error(data.error || 'That did not work. Please try again.');
  return data;
}

export function wallpaperUrl(pack: ThemePack | null | undefined, local = false, frame = 0): string | undefined {
  if (!pack?.wallpaper) return undefined;
  if(pack.wallpapers?.length){const image=pack.wallpapers[frame%pack.wallpapers.length];return ['alpine','dunes'].includes(image)?`/wallpapers/${image}.jpg`:local?`/wallpapers/theme/${pack.id}/${frame%pack.wallpapers.length}.jpg`:image;}
  return ['alpine','dunes'].includes(pack.wallpaper) ? `/wallpapers/${pack.wallpaper}.jpg` : local ? `/wallpapers/theme/${pack.id}.jpg` : pack.wallpaper;
}
