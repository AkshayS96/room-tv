import {ImageResponse} from 'next/og';
export const alt='Room — an ad-free TV home screen you can customise from your phone';
export const size={width:1200,height:630};
export const contentType='image/png';
export default function Image(){
  return new ImageResponse(<div style={{display:'flex',width:'100%',height:'100%',background:'#fffaf2',color:'#302047',padding:70,flexDirection:'column',justifyContent:'space-between',fontFamily:'sans-serif'}}><div style={{display:'flex',fontSize:46,fontWeight:700}}>room.</div><div style={{display:'flex',flexDirection:'column'}}><div style={{display:'flex',fontSize:76,fontWeight:700,lineHeight:1.1}}>Your TV. Your style.</div><div style={{display:'flex',fontSize:34,color:'#7148e8',marginTop:28}}>An ad-free home, customised from your phone.</div></div><div style={{display:'flex',fontSize:25}}>Android TV & Google TV · Free to use · useroom.app</div></div>,size);
}
