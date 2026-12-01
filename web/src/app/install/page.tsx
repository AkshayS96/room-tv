import PublicShell from '../../public-shell';
import InstallGuide from '../../install-guide';
import {betaContact,publicMetadata} from '../../public-site';
export const metadata=publicMetadata('/install');
export default function InstallPage(){
  const apkReady=Boolean(process.env.ROOM_RELEASE_MANIFEST_URL);
  return <PublicShell><header className="guide-heading"><p className="guide-eyebrow">ROOM BETA</p><h1>Install Room.<br/><em>Make it yours.</em></h1><p>Get the free beta, then choose your first TV theme from your phone.</p></header>
    <details className="guide-callout install-requirements"><summary>Check your TV and Google account</summary><p>You need Android TV or Google TV running Android 8+, a phone or laptop, and the same home Wi-Fi. Room needs no Room account. Google requires an account for beta access. <a href="/compatibility">Check your TV</a>.</p></details>
    <InstallGuide contact={betaContact()}/>
    <noscript><section className="guide-callout"><h2>Install without the interactive guide</h2><ol className="guide-steps"><li><a href="https://groups.google.com/g/room-beta/about">Join Room Beta</a> with the Google account used on your TV.</li><li><a href="https://play.google.com/apps/testing/com.room.tv">Become a tester on Google Play</a> with the same account.</li><li><a href="https://play.google.com/store/apps/details?id=com.room.tv">Open the direct Play listing</a> and choose your compatible TV if offered.</li><li>Open Room Studio on the TV and <a href="/guides/customise-android-tv">follow the customisation guide</a>.</li></ol></section></noscript>
    {apkReady&&<details className="guide-help"><summary>Prefer an APK instead of the Play beta?</summary><p><a href="/downloads/room.apk">Download the official Room APK</a>, transfer it to your TV using USB or a file transfer app, and open it with a file manager. Allow installation from that source when Android asks. APK installation does not enrol you in the Google Play test. Website and Play updates must use compatible signing certificates.</p></details>}
    <section className="guide-section"><h2>A little testing goes a long way.</h2><p>If you join the Play beta, please stay opted in for at least two weeks and try Room in your normal routine. Tell us your TV model and where setup gets confusing in the <a href="https://groups.google.com/g/room-beta" target="_blank" rel="noopener noreferrer">beta group</a>. Don’t include your local TV address or private account details.</p><p>Changed your mind? <a href="/guides/change-default-launcher#switch-back">Switch back to your previous launcher anytime</a>.</p></section>
  </PublicShell>;
}
