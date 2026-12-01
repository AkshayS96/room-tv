import type { Metadata } from 'next';
import {publicMetadata} from '../../../public-site';

export const metadata: Metadata = {
  ...publicMetadata('/privacy'),
  title: 'Privacy Policy | Room',
  description: 'How Room handles local TV data, website analytics, optional permissions and your privacy choices.',
  alternates: { canonical: '/privacy' },
};

export default function PrivacyPage() {
  return (
    <article className="legal-document">
      <span className="public-kicker">YOUR PRIVACY</span>
      <h1>Privacy Policy</h1>
      <p className="legal-date">Last updated: <time dateTime="2026-12-01">1 December 2026</time></p>
      <p className="legal-summary">Room keeps your TV settings and photos on your TV. Editing happens over your local network. The website uses limited public-website analytics.</p>

      <section>
        <h2>1. What this covers</h2>
        <p>This policy covers the Room website, Android TV launcher, local editor, downloads and themes. Room requires no account and does not sell personal information or use it for targeted advertising.</p>
      </section>

      <section>
        <h2>2. Local TV data</h2>
        <p>Room uses the following data for the features you choose:</p>
        <ul>
          <li><strong>Settings and photos:</strong> your TV name, layout, app arrangement, preferences, themes and uploaded wallpapers.</li>
          <li><strong>Apps and files:</strong> installed app names, identifiers and status; optional storage statistics; and shared TV or USB file listings when you authorize Android debugging. App changes are recorded locally for Undo.</li>
          <li><strong>Access and discovery:</strong> your TV’s Room identifier and local address, a protected editor PIN if configured, and temporary unlock tokens.</li>
        </ul>
        <p>This data stays on your TV and connected browsers. Discovery and edits go directly over your local network. TV settings, app lists, file listings, uploaded photos and PIN credentials are not uploaded to Room’s website.</p>
      </section>

      <section>
        <h2>3. Permissions</h2>
        <p>Network permissions support local editing and discovery. Your browser may request local-network access. Room does not need GPS location for discovery.</p>
        <p>Optional Usage Access provides app storage statistics. Android debugging enables supported app and file actions. Optional accessibility helpers process remote keys and foreground app/window identifiers locally for Home and input controls; they do not retrieve screen text or upload events.</p>
        <p>You can revoke these optional permissions in Android settings.</p>
      </section>

      <section>
        <h2>4. Website and downloads</h2>
        <p>Vercel hosts the website. Hosting and download providers receive request information such as IP address, requested resource, browser and request time to deliver content and protect the service.</p>
        <p>Vercel Web Analytics provides aggregate public-page statistics, including visits, referrers, browser/device categories and approximate country. It uses no analytics cookies. Room removes query strings and fragments from pageview events and excludes local TV addresses and editor activity. Only an explicit list of public pages is counted, including installation and help guides. Visiting the optional setup thank-you page is a self-reported confirmation, not an automatic verification of a TV installation. The TV app and offline editor have no analytics integration. See <a href="https://vercel.com/docs/analytics/privacy-policy">Vercel’s analytics privacy documentation</a> and <a href="https://vercel.com/legal/privacy-notice">privacy notice</a>.</p>
      </section>

      <section>
        <h2>5. Browser storage</h2>
        <p>Your browser remembers saved TV names, identifiers and addresses until you forget them or clear site data. Connection guidance and temporary unlock tokens use session storage for the tab’s session. Clear the website’s and local editor’s browser data separately.</p>
      </section>

      <section>
        <h2>6. Third-party services</h2>
        <p>If you email a beta-access request, your email and the details you provide are used to handle that request and tester access, not to subscribe you to marketing. Contact the developer to ask for removal from the tester list. Google manages Group membership and Play test opt-in under its own policies.</p><p>External apps, wallpaper hosts, stores and optional payment services have their own privacy policies. If you configure a DNS provider on your TV or router, it receives DNS queries under its own policy, such as <a href="https://adguard-dns.io/en/privacy.html">AdGuard DNS’s privacy policy</a>. Saving a DNS preference in Room alone does not enable it.</p>
      </section>

      <section>
        <h2>7. Security</h2>
        <p>The website uses HTTPS. The TV editor uses unencrypted local HTTP. Use a trusted private network and keep the editor off the public internet. Without an editor PIN, anyone who can reach it can make changes. A PIN controls access but does not encrypt traffic. You can disable browser editing or local discovery on the TV.</p>
      </section>

      <section>
        <h2>8. Retention and deletion</h2>
        <p>Local TV data remains until replaced, removed, or deleted by clearing Room’s app data or uninstalling. Android backup is disabled. Shared/USB files and exports remain until separately deleted. You can remove downloaded themes and unused Room photos through the editor.</p>
        <p>Restore app changes before clearing Room’s data if you need Undo. Clearing data does not undo Android or DNS settings. File and photo deletion is permanent. Room has no cloud copy of your TV content and cannot remove local data remotely.</p>
        <p>Hosting logs and aggregate analytics follow the providers’ retention policies. Your privacy rights depend on applicable law and may include access, correction, deletion, objection and complaints to a data protection authority.</p>
      </section>

      <section>
        <h2>9. Family use</h2>
        <p>Adults should manage Room and the content available on their TV. Kids Home stores app selections locally and creates no child accounts or cloud profiles.</p>
      </section>

      <section>
        <h2>10. Changes</h2>
        <p>Updates will appear here with a revised date. Consent will be requested where required by law.</p>
        <p>See also the <a href="/terms">Terms of Use</a>.</p>
      </section>
    </article>
  );
}
