import type { ReactNode } from 'react';
import { ArrowLeft, Tv } from 'lucide-react';
import PublicHeaderActions from '../../public-header-actions';
import {sourceUrl,supportUrl} from '../../public-site';
import '../public.css';
import './legal.css';

export default function LegalLayout({ children }: { children: ReactNode }) {
  const support=supportUrl(),source=sourceUrl();
  return (
    <div className="public-site legal-site">
      <a className="public-skip" href="#main">Skip to content</a>
      <header className="public-nav">
        <a className="wordmark" href="/" aria-label="Room home">
          <span className="brand-icon"><Tv size={24} /></span>room<span className="brand-dot">.</span>
        </a>
        <a className="legal-back" href="/"><ArrowLeft size={18} />Back to Room</a>
        <PublicHeaderActions support={support} source={source}/>
      </header>
      <main id="main" className="legal-main">{children}</main>
      <footer className="public-footer">
        <a className="wordmark" href="/">room.</a>
        <span>A little more home.</span>
        <nav aria-label="Footer navigation">
          <a href="/privacy">Privacy Policy</a>
          <a href="/terms">Terms of Use</a>
        </nav>
      </footer>
    </div>
  );
}
