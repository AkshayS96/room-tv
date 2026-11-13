import { createRoot } from 'react-dom/client';
import Studio from './studio';

// The TV address is the connection. No account, pairing code or browser credential.
createRoot(document.getElementById('root')!).render(<Studio local />);
