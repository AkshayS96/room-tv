/** Public content paths only. Never add TV addresses or editor routes here. */
export const publicPages = [
  {path:'/', title:'Room — Ad-Free Android TV & Google TV Launcher', description:'Make your TV feel like yours. Room is a free, ad-free Android TV and Google TV launcher with themes, photos and a local editor on your phone.'},
  {path:'/install', title:'Install Room on Android TV or Google TV', description:'Join the Room beta, opt in on Google Play and install on your TV. Follow the guided setup to customise your first Home screen.'},
  {path:'/guides', title:'Room Setup Guides for Android TV & Google TV', description:'Practical guides to installing Room, customising your TV from a phone, changing your launcher and fixing local connections.'},
  {path:'/guides/customise-android-tv', title:'Customise Your Android TV Home Screen from Your Phone', description:'Change your Android TV or Google TV theme, wallpaper and favourite apps using Room on the same home Wi-Fi.'},
  {path:'/guides/change-default-launcher', title:'Change Your Android TV or Google TV Default Launcher', description:'Try Room before switching your Home screen. Learn how to choose a default launcher, handle remote differences and switch back.'},
  {path:'/guides/phone-cannot-find-tv', title:'Phone Cannot Find Your Room TV? Connection Help', description:'Fix Room connection problems with same-network checks, browser permissions, the TV QR code and a manual editor address.'},
  {path:'/compatibility', title:'Room TV Compatibility — Android TV & Google TV', description:'Check operating-system requirements and setup limits before installing Room. Android TV and Google TV need Android 8 or newer.'},
  {path:'/privacy', title:'Privacy Policy | Room', description:'How Room handles local TV data, website analytics, optional permissions and your privacy choices.'},
  {path:'/terms', title:'Terms of Use | Room', description:'Terms for using the Room website, TV launcher and local editor.'},
];

export const publicAnalyticsPaths = new Set([...publicPages.map(page=>page.path), '/install/complete']);
