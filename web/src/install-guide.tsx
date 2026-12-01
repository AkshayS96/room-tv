'use client';
import {useEffect,useRef,useState} from 'react';

const steps=['Join the beta','Opt in on Play','Install on your TV','Make it yours'];
const progressKey='room.install.step.v1';
export default function InstallGuide({contact}:{contact:string}) {
  const [step,setStep]=useState(0),[ready,setReady]=useState(false);
  const heading=useRef<HTMLHeadingElement>(null);
  useEffect(()=>{
    try {const saved=sessionStorage.getItem(progressKey);if(saved!==null&&/^[0-3]$/.test(saved))setStep(Number(saved));}catch{}
    setReady(true);
  },[]);
  function go(next:number){setStep(next);try{sessionStorage.setItem(progressKey,String(next));}catch{}requestAnimationFrame(()=>heading.current?.focus());}
  return <section className="install-wizard" aria-label="Guided beta installation" aria-busy={!ready}>
    <ol className="install-progress" aria-label="Installation steps">{steps.map((title,index)=><li key={title}><button type="button" onClick={()=>go(index)} aria-current={step===index?'step':undefined}><span aria-hidden="true">{index+1}</span>{title}</button></li>)}</ol>
    <div className="install-current">
      <p className="guide-eyebrow">STEP {step+1} OF {steps.length}</p>
      <h2 ref={heading} tabIndex={-1}>{steps[step]}</h2>
      {step===0&&<>
        <p>Open the group with the <strong>Google account used on your TV</strong> and choose <strong>Join group</strong>. Select <strong>No email</strong> if you prefer.</p>
        <a className="button primary" href="https://groups.google.com/g/room-beta/about" target="_blank" rel="noopener noreferrer">Open Room Beta group</a>
        <p className="guide-note">Google opens in a new tab. Return here after joining. If you see “Leave group”, you’re already a member.</p>
        {contact&&<details className="guide-help"><summary>Prefer help joining by email?</summary><p>Email <a href={`mailto:${contact}?subject=${encodeURIComponent('Room beta invitation')}`}>{contact}</a> with the Google Play email you use on your TV and ask for beta access. Wait for confirmation that you have been added, then continue to step 2. Don’t post your email publicly.</p><p>Your email is used to handle your beta request. You are not added to a marketing list.</p></details>}
        <button type="button" className="button secondary next-step" onClick={()=>go(1)}>I’ve joined or received access — next</button>
      </>}
      {step===1&&<>
        <p>On Google’s testing page, check your Google account and choose <strong>Become a tester</strong>. Joining the Group alone doesn’t opt you into the Play test.</p>
        <a className="button primary" href="https://play.google.com/apps/testing/com.room.tv" target="_blank" rel="noopener noreferrer">Open Google Play beta signup</a>
        <details className="guide-help"><summary>“App not available” or no testing access?</summary><p>Check that the account shown on Google Play matches the account you used to join the group. Confirm that you joined in step 1. Access updates may take time; return to the signup page and try again. If it still fails, <a href="https://groups.google.com/g/room-beta/about" target="_blank" rel="noopener noreferrer">contact the group owners</a> with the exact error.</p></details>
        <button type="button" className="button secondary next-step" onClick={()=>go(2)}>I’ve become a tester — next</button>
      </>}
      {step===2&&<>
        <p>Open the direct Play listing <strong>after opting in</strong>. If Google Play offers a device selector, choose your compatible TV and install Room there.</p>
        <a className="button primary" href="https://play.google.com/store/apps/details?id=com.room.tv" target="_blank" rel="noopener noreferrer">Open Room in Google Play</a>
        <p>You won’t find this closed beta by searching Google Play. If the TV isn’t listed, check that it uses the same Google account and runs Android TV or Google TV with Android 8 or later. See <a href="/compatibility">compatibility and setup limits</a>.</p>
        <p>After installation, find <strong>Room Studio</strong> in your TV’s apps and open it.</p>
        <button type="button" className="button secondary next-step" onClick={()=>go(3)}>Room Studio is open on my TV — next</button>
      </>}
      {step===3&&<>
        <p>Connect your phone or laptop to the same home Wi-Fi as your TV. In Room Studio, scan the QR code or enter the full editor address shown on the TV.</p>
        <ol className="guide-steps"><li>If your build asks you to choose a Home screen first, select <strong>Customize first</strong>. You can skip optional remote helpers.</li><li>In the editor, open <strong>Themes</strong>, choose a theme and select <strong>Use theme</strong>. For app order, photos and layout, open <strong>Home</strong> and choose <strong>Apply changes</strong>.</li><li>On your TV, select <strong>Open Home screen</strong> to see the result. Make Room your default Home only when you’re ready.</li></ol>
        <div className="guide-actions"><a className="button primary" href="/guides/customise-android-tv">Follow the customisation guide</a><a className="button secondary" href="/guides/phone-cannot-find-tv">Help connecting</a></div>
        <div className="setup-checkin"><h3>Applied your first theme on the TV?</h3><p>Optionally let us know you reached the finish. This opens a thank-you page counted in aggregate website visits; it sends no TV details.</p><a className="button secondary" href="/install/complete">Yes, my first theme is on my TV</a></div>
      </>}
      <div className="install-bottom">{step>0&&<button type="button" className="guide-text-button" onClick={()=>go(step-1)}>Previous step</button>}<span>Your chosen step stays in this browser tab. Room can’t verify your Google signup or TV installation.</span></div>
    </div>
  </section>;
}
