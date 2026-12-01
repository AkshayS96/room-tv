# Room beta recruitment and launch

The goal is a real TV owner applying their first theme, then using Room in their
normal routine. Group joins, Play opt-ins, installation and successful setup are
different milestones. None of these actions should be reported as another.

## Ready-to-use recruitment post

Title: **I made an ad-free Android TV home screen you can customise from your phone**

I've been building Room for Android TV and Google TV. Choose a theme, add your
own photo and arrange favourite apps from a phone or laptop on the same Wi-Fi.
Your layout and photos stay on the TV. Room's Home screen has no ads; streaming
apps keep their own ads.

I'm looking for TV owners to try the free beta for a couple of weeks and tell
me where setup gets confusing. Android 8 or newer is required. Home-button
behaviour varies by model, and you can try the look before changing your
default launcher.

Install guide: https://www.useroom.app/install
Compatibility: https://www.useroom.app/compatibility

If you try it, tell me your TV model and whether you got your first theme onto
the screen. Honest feedback is welcome, including the annoying bits. Please
don't post your Google email or TV's local address publicly.

Use this after the guide is live. Disclose that you made the app. Follow each
community's promotion rules; don't mass-post or claim endorsements.

## Short invitation for someone you already know

“I've built Room, a free Android TV home screen you can change from your phone.
Would you like to try it on your TV? I can help you through setup. I'd like to
know your TV model and what was confusing, even if you decide not to keep it.
Here's the guide: https://www.useroom.app/install”

This is draft copy, not permission for an agent to send messages. Ask people
individually and respect a decline. Do not buy reviews or manufacture test use.

## Creator outreach draft

“Hi! I make Room, an ad-free Android TV / Google TV launcher with a local browser
editor. You can change a theme on your phone and see it on your TV. I'm testing
setup across different TV models and thought it might fit your customisation
coverage. Here are the guide and compatibility limits:
https://www.useroom.app/install and https://www.useroom.app/compatibility.
If you'd like to try it, I'm happy to help with setup. There is no expectation
of a positive review.”

## 25-second demo shot list

Record the real TV and phone together. Don't show emails, IP addresses, PINs,
notification previews or account selectors. A browser mockup is labelled a
browser preview and is never passed off as a physical-TV recording.

| Time | Picture | Caption / voiceover |
| --- | --- | --- |
| 0–4s | The TV running Room, with the phone beside it | “Your TV. Your style.” |
| 4–9s | Phone opens the TV editor using its QR code | “Open your TV's editor on the same Wi-Fi.” |
| 9–16s | Choose a different theme; select Use theme | “Choose a look from your phone.” |
| 16–21s | Show that theme on the real TV | “Make yourself at home.” |
| 21–25s | End card with useroom.app/install | “Free Android TV & Google TV beta.” |

Export a horizontal version for the website and a vertical crop that keeps
both devices legible. Include captions. An actual “before” shot must show the
real prior state; don't imply another launcher's features were removed by Room.
Physical recording remains a manual task when the TV isn't available to the
agent. The homepage's theme controls provide an honest browser preview meanwhile.

## First two weeks

1. Personally help five willing TV owners install. Ask them to describe what
   they see without coaching each action first. Record the failed step, model,
   build and eventual outcome in private notes, omitting unnecessary identifiers.
2. Fix the most common blockers. Aim for about 20 interested testers if this
   account needs 12 continuously opted-in testers for 14 days. Check the actual
   account requirement in Play Console; Google can require further testing.
3. Share the demo and installation guide in a small number of relevant communities
   that allow it. Approach a few relevant creators using the draft above.
4. Invite feedback at first theme application and after ordinary use. Don't ask
   people to fabricate daily sessions or positive reviews.
5. Publish specific compatibility findings only after reviewing actual reports.

## Measurement

Vercel's existing pageview integration counts only an explicit list of public
pages on the canonical origin. It strips queries/fragments and rejects arbitrary
paths, previews, local origins, editor routes and all custom events. There are
no new paid analytics dependencies or custom-event requirements.

- `/install` visits indicate interest, not Play signup.
- Google Group membership is visible in Groups; Play opt-in/availability belongs
  in Play Console. The website doesn't verify external account state.
- `/install/complete` visits are **voluntary self-reported setup confirmations**.
  They can include repeats and are not unique verified TV installations.
- The APK and offline editor do not report activity. No automated first-theme
  telemetry, TV identity or email is sent to website analytics.
- Use the device-model/step feedback in reports to explain failures; pageview
  counts alone cannot establish why users dropped off.

## Optional assisted invitation

`ROOM_BETA_CONTACT_EMAIL` enables a monitored email link on the install page.
It collects nothing in Room's backend; the visitor chooses to send an email in
their own mail client. Handle requests privately and don't add a marketing list.

Before enabling it, confirm the actual access process in Play Console. It supports
email lists or Google Groups. Don't switch the existing track's access method
and accidentally revoke current testers. For a small cohort, you can add willing
users to the existing Google Group or configure a separate email-based test
without disrupting the current cohort. They must still opt in on Google Play.

Sources: [test setup](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en),
[personal-account testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en).
