import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: 'Privacy Policy | Room',
  description: 'How Room handles local TV data, website analytics, optional permissions and your privacy choices.',
  alternates: { canonical: '/privacy' },
};

export default function PrivacyPage() {
  return (
    <article className="legal-document">
      <span className="public-kicker">YOUR PRIVACY</span>
      <h1>Privacy Policy</h1>
      <p className="legal-date">Effective and last updated: <time dateTime="2026-11-13">13 November 2026</time></p>
      <p className="legal-summary">Your TV stays yours. Room stores your home screen, photos and settings on your TV. Editing happens directly over your local network. The public website uses limited analytics to understand homepage visits.</p>

      <section>
        <h2>1. Who we are and what this covers</h2>
        <p>Room is developed by Akshay Solanki. This policy covers the Room website at www.useroom.app, the Room Android TV launcher (com.room.tv), its local browser editor and the public downloads and theme catalog.</p>
        <p>Room does not require an account. We do not sell your personal information, use it for targeted advertising or include advertising or analytics SDKs in the TV launcher or its offline editor.</p>
      </section>

      <section>
        <h2>2. Data used on your TV and local network</h2>
        <p>Room accesses and stores the information needed to provide the features you choose:</p>
        <ul>
          <li><strong>Home screen and themes:</strong> your TV name, layout, app arrangement, preferences, installed themes and photos you upload as wallpapers are stored on the TV.</li>
          <li><strong>Installed apps and storage:</strong> app names, package identifiers and status let Room display and manage apps. Optional Android Usage Access provides per-app storage statistics.</li>
          <li><strong>Files and maintenance:</strong> when you authorize local Android debugging (ADB), Room can list shared TV and USB files and carry out the app and file actions you request. A local restore journal records prior app states for Undo. Room stores its debugging key privately on the TV.</li>
          <li><strong>Editor protection:</strong> an optional editor PIN is stored as a salted password-derived value on the TV. Temporary unlock tokens authorize changes for up to 15 minutes.</li>
          <li><strong>Discovery:</strong> Room advertises a local hostname and editor address using Bonjour/mDNS. When you use connection features, your browser contacts TVs directly and reads their Room identifier, name and local address. TVs may supply local discovery hints for other Room TVs.</li>
        </ul>
        <p>TV settings, app inventories, local file listings, uploaded photos and PIN credentials are not uploaded to Room’s public website. Photos travel directly from your browser to the TV. Exporting a theme saves a file to your device; you decide whether to share it.</p>
      </section>

      <section>
        <h2>3. Optional permissions and accessibility</h2>
        <p>Network permissions let the TV host its editor and advertise locally. Your browser may ask for local-network permission when connecting. Room does not request GPS location for discovery.</p>
        <p>Optional accessibility helpers handle remote keys and supported Home or input actions. Depending on enabled features, they process remote key events and foreground app/window identifiers on the TV. They do not retrieve screen text or upload accessibility events to Room. You can disable these helpers in Android’s Accessibility settings.</p>
        <p>Usage Access and Android debugging are optional and can be revoked in the TV’s Android settings. Room’s core home screen and layout editing do not require debugging authorization.</p>
      </section>

      <section>
        <h2>4. Website hosting, analytics and downloads</h2>
        <p>Vercel hosts the public website. Website and download providers receive normal request information, such as your IP address, requested resource, browser information and request time, to deliver content, operate the service and protect it against abuse.</p>
        <p>We use Vercel Web Analytics for aggregate homepage statistics, including visits, referring sites, browser/device categories and approximate country derived from the request. Vercel describes this analytics service as cookie-free and uses a temporary visitor hash that is discarded after 24 hours. This does not mean aggregate statistics are deleted after 24 hours. See <a href="https://vercel.com/docs/analytics/privacy-policy">Vercel’s analytics privacy documentation</a> and <a href="https://vercel.com/legal/privacy-notice">privacy notice</a>.</p>
        <p>Room restricts analytics events to the canonical homepage and strips URL query strings and fragments before sending those pageview events. Local TV addresses in QR fragments, editor routes, settings and custom events are excluded. The TV’s offline editor has no analytics integration.</p>
        <p>Opening the public theme catalog or downloading an APK, theme or external wallpaper makes a request to the relevant website or asset host, which receives ordinary network request information. We do not send your TV’s app inventory, settings or photos with those requests.</p>
      </section>

      <section>
        <h2>5. Browser storage</h2>
        <p>The website remembers recently opened TV names, identifiers and local addresses in your browser’s local storage. Connection guidance and pending QR targets use session storage. The local editor uses session storage for temporary unlock tokens; a development preview may save its layout in local storage.</p>
        <p>These browser records are not a cloud TV directory. You can forget saved TVs from the homepage, clear the website’s browser data, or clear the local editor’s browser data separately. Local storage remains until removed; session storage lasts for the browser tab’s session.</p>
      </section>

      <section>
        <h2>6. Third-party services you choose</h2>
        <p>If you configure AdGuard or another DNS provider in Android or your router, that provider receives DNS queries under its own policy. Saving a DNS preference in Room alone does not enable it. See <a href="https://adguard-dns.io/en/privacy.html">AdGuard DNS’s privacy policy</a> if you choose that provider.</p>
        <p>External apps, wallpaper hosts, app stores and any optional support/payment page have their own terms and privacy practices. Room does not receive your payment card details from an external checkout.</p>
      </section>

      <section>
        <h2>7. Security and access</h2>
        <p>The public website uses HTTPS. The TV editor uses local HTTP, so local editing traffic is not encrypted by HTTPS. Use a trusted private network and do not expose the editor to the public internet. Anyone able to reach the editor on your network can make changes when an editor PIN is not configured. A PIN controls access; it does not encrypt network traffic.</p>
        <p>You can set an editor PIN, lock the current browser, disable browser editing or turn off local discovery in Room Studio on the TV. No system can guarantee absolute security.</p>
      </section>

      <section>
        <h2>8. Retention, deletion and your choices</h2>
        <p>TV settings, themes, wallpaper files, PIN credentials and the app restore journal remain in Room’s private storage until replaced or removed, or until you clear Room’s app data or uninstall it. Android backup is disabled for Room. You can remove downloaded themes and unused Room photos through the editor. Files on shared or USB storage and exported files are separate and remain until you delete them.</p>
        <p>Restore app changes and choose another default Home app before clearing Room’s data or uninstalling if you need those recovery options. Clearing Room does not automatically undo Android app changes, DNS settings or accessibility settings. File and photo deletion is permanent.</p>
        <p>Hosting logs and aggregate analytics are retained under the relevant provider’s service settings and retention policies. We do not maintain a cloud copy of your TV content and cannot retrieve or delete local TV or browser data remotely.</p>
        <p>If you contact us, we use the information you provide to respond and handle your request. We retain that correspondence only as needed to resolve it and meet applicable legal obligations. Depending on your location, you may have rights to access, correct, delete or restrict personal information, object to processing, withdraw consent where applicable, or complain to your local data protection authority.</p>
      </section>

      <section>
        <h2>9. Children and family use</h2>
        <p>Room is intended to be installed and managed by an adult. Kids Home lets a parent choose a simpler set of apps locally; it does not create child accounts or send child profiles to Room. Parents remain responsible for the apps and content available on their TV.</p>
      </section>

      <section>
        <h2>10. Changes and contact</h2>
        <p>We will publish changes on this page and update the date above. Material changes to how data is handled will be explained before they take effect, with consent requested where required.</p>
        <p>For privacy questions or requests, contact Akshay Solanki using the contact details published on this website.</p>
        <p>See also the <a href="/terms">Terms of Use</a>.</p>
      </section>
    </article>
  );
}
