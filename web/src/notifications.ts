export function notify(message:string){window.dispatchEvent(new CustomEvent('room-notice',{detail:message}));}
