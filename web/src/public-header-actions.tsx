import {Coffee, Github} from 'lucide-react';

export default function PublicHeaderActions({support,source}:{support:string;source:string}) {
  if (!support&&!source) return null;
  return <nav className="public-header-actions" aria-label="Source and support">
    {source&&<a className="header-source" href={source} target="_blank" rel="noopener noreferrer"><Github size={18} aria-hidden="true"/>GitHub</a>}
    {support&&<a className="header-support" href={support} target="_blank" rel="noopener noreferrer"><Coffee size={18} aria-hidden="true"/>Support Room</a>}
  </nav>;
}
