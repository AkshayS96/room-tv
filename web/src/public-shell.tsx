import type {ReactNode} from 'react';
import {Tv} from 'lucide-react';
import {sourceUrl, supportUrl} from './public-site';
import PublicHeaderActions from './public-header-actions';
import './app/public.css';
import './app/guides.css';

export default function PublicShell({children}:{children:ReactNode}) {
  const support=supportUrl(),source=sourceUrl();
  return <div className="public-site guide-site">
    <a className="public-skip" href="#main">Skip to content</a>
    <header className="public-nav"><a className="wordmark" href="/" aria-label="Room home"><span className="brand-icon"><Tv size={24}/></span>room<span className="brand-dot">.</span></a><nav className="public-primary-nav" aria-label="Website navigation"><a href="/guides">Guides</a><a href="/install">Install Room</a><a className="nav-connect" href="/#connect">Open my TV</a></nav><PublicHeaderActions support={support} source={source}/></header>
    <main id="main" className="guide-main">{children}</main>
    <footer className="public-footer"><a className="wordmark" href="/">room.</a><nav aria-label="Footer navigation"><a href="/install">Install</a><a href="/guides">Guides</a><a href="/compatibility">Compatibility</a>{source&&<a href={source} target="_blank" rel="noopener noreferrer">Source on GitHub</a>}{support&&<a href={support} target="_blank" rel="noopener noreferrer">Support Room</a>}<a href="/privacy">Privacy</a><a href="/terms">Terms</a></nav></footer>
  </div>;
}
