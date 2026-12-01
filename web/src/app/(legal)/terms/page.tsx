import type { Metadata } from 'next';
import {publicMetadata} from '../../../public-site';

export const metadata: Metadata = {
  ...publicMetadata('/terms'),
  title: 'Terms of Use | Room',
  description: 'Terms for using the Room website, Android TV launcher, local editor, downloads and themes.',
  alternates: { canonical: '/terms' },
};

export default function TermsPage() {
  return (
    <article className="legal-document">
      <span className="public-kicker">USING ROOM</span>
      <h1>Terms of Use</h1>
      <p className="legal-date">Last updated: <time dateTime="2026-11-14">14 November 2026</time></p>
      <p className="legal-summary">Use Room on devices and networks you’re authorized to manage. Review changes before applying them and back up important files.</p>

      <section>
        <h2>1. About these terms</h2>
        <p>These terms cover the Room website, Android TV launcher, local editor, downloads and themes. By using Room, you agree to them. If you cannot legally agree yourself, use Room under a parent or guardian’s supervision.</p>
      </section>

      <section>
        <h2>2. Permission to use Room</h2>
        <p>Room is currently free and requires no account. Use it lawfully on devices and networks you own or have permission to manage.</p>
        <p>Software, fonts and dependencies remain subject to their included licences. These terms do not reduce rights granted by those licences. Third party names, logos and content belong to their owners.</p>
      </section>

      <section>
        <h2>3. Your responsibilities</h2>
        <p>Protect your network and editor PIN. Local editing uses unencrypted HTTP; use a trusted private network and disable editing when unwanted.</p>
        <p>You keep ownership of your content and must have permission to use it. Do not use Room for unauthorized access, unlawful content, malicious files or disruption of services.</p>
      </section>

      <section>
        <h2>4. Changes and recovery</h2>
        <p>App, Home screen and TV setting changes can affect other features. Some actions need optional Android permissions or debugging authorization.</p>
        <p>Undo covers supported app changes, not deleted files, photos or cleared caches. Deletion is permanent. Keep backups and restore app changes before clearing Room’s data or uninstalling if you need recovery options.</p>
      </section>

      <section>
        <h2>5. Availability and third parties</h2>
        <p>Room is early access software. Compatibility and performance depend on your device, browser and network. Features, downloads and themes may change or become unavailable.</p>
        <p>Third party apps and services have their own terms. DNS filtering cannot remove every ad, and Kids Home does not guarantee that all unsuitable content is blocked. Optional support contributions follow the checkout provider’s disclosed terms and applicable law.</p>
      </section>

      <section>
        <h2>6. Privacy</h2>
        <p>See the <a href="/privacy">Privacy Policy</a> for data handling and deletion details.</p>
      </section>

      <section>
        <h2>7. Warranties and liability</h2>
        <p>To the extent permitted by law, Room is provided “as is” and “as available”, without warranties. Room’s contributors are not liable for indirect or consequential losses, lost profits, lost data or service interruptions arising from its use.</p>
        <p>Nothing here limits mandatory consumer rights or liability that cannot legally be excluded.</p>
      </section>

      <section>
        <h2>8. Updates and ending use</h2>
        <p>You can stop using Room at any time. Website access may be restricted to address abuse or security issues. Updated terms will appear here with a revised date; continued use indicates acceptance where permitted by law. Existing software licence rights continue under those licences.</p>
      </section>
    </article>
  );
}
