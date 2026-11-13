import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: 'Terms of Use | Room',
  description: 'Terms for using the Room website, Android TV launcher, local editor, downloads and themes.',
  alternates: { canonical: '/terms' },
};

export default function TermsPage() {
  return (
    <article className="legal-document">
      <span className="public-kicker">USING ROOM</span>
      <h1>Terms of Use</h1>
      <p className="legal-date">Effective and last updated: <time dateTime="2026-11-13">13 November 2026</time></p>
      <p className="legal-summary">Room helps you make your TV your own. Use it on devices and networks you’re authorized to manage, review changes before applying them, and keep copies of anything you want to preserve.</p>

      <section>
        <h2>1. About these terms</h2>
        <p>These terms apply to the Room website at www.useroom.app, the Room Android TV launcher, its local browser editor, downloads and theme catalog, provided by Akshay Solanki. By using Room, you agree to these terms. If you do not agree, stop using it.</p>
        <p>You must be able to enter a binding agreement under the laws that apply to you, or use Room with a parent or guardian who agrees to these terms and supervises your use.</p>
      </section>

      <section>
        <h2>2. Permission to use Room</h2>
        <p>You may use Room for lawful purposes on TVs and networks you own or are authorized to manage. Room is currently free to use and does not require an account. Any future paid feature will have its price and applicable terms disclosed before purchase.</p>
        <p>Software and third-party components remain subject to their included licences, including the MIT licence and font and dependency notices. These terms do not remove rights granted by those licences. Third-party names, logos and app content belong to their respective owners.</p>
      </section>

      <section>
        <h2>3. Your network, access and content</h2>
        <p>You are responsible for your device, network access, editor PIN and anyone you allow to control the TV. Local browser editing uses HTTP on your network. Use a trusted private network, set an editor PIN if needed, and disable browser editing when you do not want local access.</p>
        <p>You retain ownership of photos and other content you provide. You must have permission to use that content. Room processes it locally to provide your chosen features; uploading a wallpaper to your TV does not publish it to Room’s website.</p>
        <p>Do not use Room to access or change someone else’s device without permission, distribute unlawful content, introduce malicious files, bypass access controls or disrupt the website or other users’ networks.</p>
      </section>

      <section>
        <h2>4. App management, storage and recovery</h2>
        <p>Some features require optional Android permissions or debugging authorization. Review every action before confirming it. Disabling apps, changing the default Home screen or altering TV settings can affect other features and may behave differently across manufacturers.</p>
        <p>Room records prior app states for supported Undo actions, but cannot guarantee recovery after later changes, a factory reset or removal of Room’s data. Restore app changes and switch to another default Home app before removing Room if you need those options.</p>
        <p>File and photo deletion is permanent. Undo for app changes does not restore deleted files, cleared caches or content removed through Android. Keep your own backups of important files and exported themes.</p>
      </section>

      <section>
        <h2>5. Compatibility and third parties</h2>
        <p>Room is early-access software. Features, performance and discovery depend on your TV, Android version, browser, network and manufacturer restrictions. We do not guarantee compatibility with every device or uninterrupted availability of the website, downloads or themes.</p>
        <p>External apps, stores, DNS providers, wallpapers and optional support/payment services are operated by third parties under their own terms. DNS filtering cannot reliably remove all advertising, including streaming ads. Kids Home is a local app-selection feature and does not guarantee that unsuitable content or other apps cannot be reached.</p>
        <p>Optional support contributions are voluntary. The checkout provider’s disclosed payment and refund terms apply, together with any rights you have under applicable law.</p>
      </section>

      <section>
        <h2>6. Privacy</h2>
        <p>The <a href="/privacy">Privacy Policy</a> explains the data Room handles, website analytics, optional permissions and how to remove local data.</p>
      </section>

      <section>
        <h2>7. Warranties and liability</h2>
        <p>To the extent permitted by applicable law, Room is provided “as is” and “as available”, without warranties of merchantability, fitness for a particular purpose or non-infringement. We do not guarantee that it will be error-free or meet every need.</p>
        <p>To the extent permitted by applicable law, Akshay Solanki and Room’s contributors are not liable for indirect or consequential losses, lost profits, lost data or interruptions arising from use of Room. Nothing in these terms excludes or limits liability that cannot lawfully be excluded or limits mandatory consumer rights or remedies.</p>
      </section>

      <section>
        <h2>8. Changes and ending use</h2>
        <p>You can stop using Room at any time. Website features, catalogs and downloads may change or be discontinued. Installed local features can continue to operate subject to your device, existing licences and any external dependencies. We may restrict access to the website to address abuse or security issues.</p>
        <p>We will publish updated terms here with a new date. Material changes will be explained before they take effect. Continued use after those changes take effect indicates acceptance, to the extent permitted by law. Rights already granted under included software licences continue under those licences.</p>
      </section>

      <section>
        <h2>9. Contact</h2>
        <p>For questions about these terms, contact Akshay Solanki using the contact details published on this website.</p>
      </section>
    </article>
  );
}
