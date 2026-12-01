import { notFound } from 'next/navigation';
import Simulator from '../../simulator';
export const metadata={title:'Room development simulator',robots:{index:false,follow:false},alternates:{canonical:'/simulator'}};
export default function Page() {
  if (process.env.NODE_ENV === 'production' && process.env.ENABLE_TV_SIMULATOR !== '1') notFound();
  return <Simulator />;
}
