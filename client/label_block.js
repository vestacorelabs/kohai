/* ================= printing stickers on a label printer =================
   1. The computer's print window at the size of one label: any label printer that is installed (USB or Bluetooth)
      prints one sticker per label, with no margins.
   2. Straight to a Bluetooth thermal printer from the browser (Chrome or Edge, on a computer or Android):
      the sticker is turned into dots and sent with the common ESC/POS raster command. Most small receipt and label
      printers understand it. Brands with their own protocol (Niimbot, Brother, Zebra) print through option 1.
   3. A picture or SVG file, for the printer's own app (already in the wizard). */
Object.assign(I18N.he,{'lb.t':'איך מדפיסים','lb.sys':'חלון ההדפסה של המחשב','lb.sysH':'לכל מדפסת שמותקנת במחשב או בטלפון, בכבל או בבלוטות\'. המדבקה מודפסת בגודל של מדבקה אחת, בלי שוליים.','lb.labelH':'גובה המדבקה בגליל','lb.auto':'לפי המדבקה',
 'lb.bt':'ישר למדפסת בבלוטות\'','lb.btH':'מדפסת תרמית קטנה, מהדפדפן עצמו (Chrome או Edge, במחשב או ב-Android). רוב המדפסות התרמיות מבינות את הפקודה. מותגים עם שפה משלהם (<bdi dir="ltr">Niimbot, Brother, Zebra</bdi>) מדפיסים דרך חלון ההדפסה או מהאפליקציה שלהם.','lb.dots':'רוחב ההדפסה',
 'lb.d384':'58 מ"מ (384 נקודות)','lb.d576':'80 מ"מ (576 נקודות)','lb.go':'לחפש מדפסת ולהדפיס','lb.noBt':'הדפדפן הזה לא תומך בבלוטות\'. ב-Chrome או ב-Edge זה עובד, או שמדפיסים דרך חלון ההדפסה.',
 'lb.file':'קובץ למדפסת','lb.fileH':'תמונה או SVG בגודל המדבקה, לפתוח באפליקציה של המדפסת.','lb.sending':'שולח למדפסת…','lb.sent':'המדבקה נשלחה למדפסת.','lb.fail':'השליחה למדפסת לא הצליחה: {x}','lb.noChar':'לא נמצא במדפסת ערוץ לשליחה. היא כנראה עובדת בשפה משלה, אז מדפיסים דרך חלון ההדפסה.','lb.cancel':'לא נבחרה מדפסת.','lb.notFound':'לא נבחרה מדפסת, או שהיא לא הופיעה ברשימה. מדפסת שלא מופיעה בחיפוש עובדת כנראה בבלוטות\' רגיל: מצמידים אותה במחשב ובוחרים "דרך יציאה טורית", או מדפיסים מחלון ההדפסה.','lb.serial':'דרך יציאה טורית (USB או בלוטות\' מוצמד)','lb.which':'"לחפש מדפסת" מוצא מדפסות בלוטות\' חסכוני (BLE). מדפסת בלוטות\' רגיל מצמידים קודם בהגדרות המחשב, ואז בוחרים "דרך יציאה טורית" (Chrome או Edge במחשב).','lb.noSerial':'הדפדפן הזה לא תומך ביציאה טורית. ב-Chrome או ב-Edge במחשב זה עובד.'});
Object.assign(I18N.en,{'lb.t':'How to print','lb.sys':'The computer\'s print window','lb.sysH':'For any printer installed on the computer or phone, by cable or Bluetooth. The sticker prints at the size of one label, with no margins.','lb.labelH':'Label height on the roll','lb.auto':'As the sticker',
 'lb.bt':'Straight to a Bluetooth printer','lb.btH':'A small thermal printer, from the browser itself (Chrome or Edge, on a computer or Android). Most thermal printers understand the command. Brands with their own language (Niimbot, Brother, Zebra) print through the print window or their own app.','lb.dots':'Print width',
 'lb.d384':'58 mm (384 dots)','lb.d576':'80 mm (576 dots)','lb.go':'Find the printer and print','lb.noBt':'This browser has no Bluetooth. It works in Chrome or Edge, or print through the print window.',
 'lb.file':'A file for the printer','lb.fileH':'A picture or SVG at the size of the sticker, to open in the printer\'s app.','lb.sending':'Sending to the printer…','lb.sent':'The sticker was sent to the printer.','lb.fail':'Sending to the printer failed: {x}','lb.noChar':'The printer has no channel to send to. It probably speaks its own language, so print through the print window.','lb.cancel':'No printer was chosen.','lb.notFound':'No printer was chosen, or it did not show up. A printer that does not show up probably uses classic Bluetooth: pair it with the computer and choose "Through a serial port", or print from the print window.','lb.serial':'Through a serial port (USB or paired Bluetooth)','lb.which':'"Find the printer" finds Bluetooth Low Energy printers. Pair a classic Bluetooth printer in the computer settings first, then choose "Through a serial port" (Chrome or Edge on a computer).','lb.noSerial':'This browser has no serial port support. It works in Chrome or Edge on a computer.'});
Object.assign(I18N.he,{"lb.reg":"מדפסת רגילה","lb.regH":"המדבקה מודפסת על דף, ברוחב שבחרת ({n} מ\"מ). גוזרים ומדביקים, או מדפיסים על דף מדבקות.","lb.regGo":"הדפסה על דף","lb.th":"מדפסת מדבקות תרמית","lb.thH":"מדפסת עם גליל של תוויות. כל מדבקה יוצאת על תווית אחת, בלי שוליים.","lb.sys":"מדפסת שמותקנת במחשב או בטלפון","lb.sysH":"בכבל או בבלוטות', דרך חלון ההדפסה. בוחרים את גובה התווית שבגליל.","lb.labelH":"גובה התווית","lb.auto":"לפי המדבקה","lb.sysGo":"פתיחת חלון ההדפסה","lb.bt":"ישר מהדפדפן, בבלוטות'","lb.btH":"בלי להתקין כלום, מ-Chrome או מ-Edge במחשב או ב-Android. רוב המדפסות התרמיות מבינות את הפקודה. מדפסות עם שפה משלהן, כמו <bdi>Niimbot</bdi>, <bdi>Brother</bdi> ו-<bdi>Zebra</bdi>, מדפיסים מחלון ההדפסה או מהאפליקציה שלהן.","lb.dots":"רוחב הגליל"});Object.assign(I18N.en,{"lb.reg":"A regular printer","lb.regH":"The sticker prints on a sheet, at the width you chose ({n} mm). Cut it out, or print on a sticker sheet.","lb.regGo":"Print on a sheet","lb.th":"A thermal label printer","lb.thH":"A printer with a roll of labels. Each sticker comes out on one label, with no margins.","lb.sys":"Installed on the computer or phone","lb.sysH":"By cable or Bluetooth, through the print window. Choose the label height on the roll.","lb.labelH":"Label height","lb.auto":"As the sticker","lb.sysGo":"Open the print window","lb.bt":"Straight from the browser, by Bluetooth","lb.btH":"Nothing to install, from Chrome or Edge on a computer or Android. Most thermal printers understand the command. Niimbot, Brother and Zebra use their own language, so print those from the print window or their own app.","lb.dots":"Roll width"});
Object.assign(I18N.he,{"lb.cancel":"לא נבחרה מדפסת.","lb.notFound":"המדפסת לא הופיעה ברשימה. החיפוש הזה מוצא רק מדפסות בלוטות' חסכוני (BLE). מדפסת בבלוטות' רגיל מצמידים קודם בהגדרות המחשב, ואז לוחצים \"דרך יציאה טורית\".","lb.eOff":"הבלוטות' במחשב כבוי, או שאין במחשב בלוטות'. מדליקים אותו בהגדרות ומנסים שוב.","lb.eBlocked":"הדפדפן חסם את הגישה למדפסת בעמוד הזה. צריך לעדכן את השרת לגרסה האחרונה.","lb.eNoPort":"לא נמצאה יציאה טורית. מחברים את המדפסת בכבל USB, או מצמידים אותה בבלוטות' בהגדרות המחשב, ומנסים שוב.","lb.eDenied":"לא ניתנה הרשאה לדפדפן לגשת למדפסת."});Object.assign(I18N.en,{"lb.cancel":"No printer was chosen.","lb.notFound":"The printer did not show up. This search finds Bluetooth Low Energy (BLE) printers only. Pair a classic Bluetooth printer in the computer settings first, then choose \"Through a serial port\".","lb.eOff":"Bluetooth is off on this computer, or it has none. Turn it on in the settings and try again.","lb.eBlocked":"The browser blocked access to the printer on this page. Update the server to the latest version.","lb.eNoPort":"No serial port was found. Connect the printer by USB, or pair it by Bluetooth in the computer settings, and try again.","lb.eDenied":"The browser was not given permission to reach the printer."});
const LB={dots:384,labelH:0,th:0};
/* the sticker as a thermal printer needs it: bigger, bold, black text (qwSvg reads LB.th) */
function lbThSvg(p){LB.th=1;try{return qwSvg(p,1)}finally{LB.th=0}}
function lbSvgSize(svg){const vb=svg.match(/viewBox="0 0 ([\d.]+) ([\d.]+)"/);return vb?{w:+vb[1],h:+vb[2]}:{w:100,h:100}}
/* 1. the print window, one label per sticker */
function lbSysPrint(){const p=postById(QW.post);if(!p)return;const svg=lbThSvg(p);const s=lbSvgSize(svg);const w=QW.size;const h=LB.labelH||Math.round(w*s.h/s.w);
 const fr=document.createElement('iframe');fr.style.cssText='position:fixed;width:0;height:0;border:0';document.body.appendChild(fr);const doc=fr.contentDocument;doc.open();
 doc.write(`<!DOCTYPE html><html><head><title>${esc(p.title)}</title><style>@page{size:${w}mm ${h}mm;margin:0}html,body{margin:0;padding:0}body{width:${w}mm;height:${h}mm;display:flex;align-items:center;justify-content:center;overflow:hidden}svg{width:${w}mm;max-height:${h}mm;height:auto}</style></head><body>${svg}</body></html>`);doc.close();
 setTimeout(()=>{try{fr.contentWindow.focus();fr.contentWindow.print()}catch(e){}setTimeout(()=>fr.remove(),1500)},250);log('ev.sticker',{x:p.title});save();closeModal()}
/* 2. Bluetooth: draw, turn into dots, and send GS v 0 in small pieces */
function lbRaster(svg,dots){return new Promise((ok,no)=>{const s=lbSvgSize(svg);const img=new Image();img.onload=()=>{/* a wide sticker goes along the roll (turned a quarter), so it prints at more than twice the size on the same paper */
 const rot=s.w>s.h*1.2;const W=dots,H=Math.max(8,Math.round(W*(rot?s.w/s.h:s.h/s.w)));
 /* drawn at 3 times the dots, and a dot prints when a third of it is dark: thin strokes of small letters stay whole */
 const K=3,c=document.createElement('canvas');c.width=W*K;c.height=H*K;const g=c.getContext('2d');g.fillStyle='#fff';g.fillRect(0,0,W*K,H*K);
 if(rot){g.translate(W*K,0);g.rotate(Math.PI/2);g.drawImage(img,0,0,H*K,W*K)}else g.drawImage(img,0,0,W*K,H*K);
 const d=g.getImageData(0,0,W*K,H*K).data;const bw=Math.ceil(W/8);const out=new Uint8Array(8+bw*H);out.set([0x1d,0x76,0x30,0,bw&255,bw>>8,H&255,H>>8]);
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){let n=0;for(let a=0;a<K;a++)for(let b=0;b<K;b++){const i=((y*K+a)*W*K+x*K+b)*4;if(.299*d[i]+.587*d[i+1]+.114*d[i+2]<140)n++}
  if(n>=3)out[8+y*bw+(x>>3)]|=0x80>>(x&7)}ok(out)};
 img.onerror=()=>no(new Error('image'));img.src='data:image/svg+xml;charset=utf-8,'+encodeURIComponent(svg)})}
const LB_SERVICES=[0x18f0,0xff00,0xffe0,0xfee7,0xae30,'e7810a71-73ae-499d-8c15-faa9aef0c3f2','49535343-fe7d-4ae5-8fa9-9fafd205e455','0000ff00-0000-1000-8000-00805f9b34fb'];
/* the same picture as dots, for a printer on a serial port: USB, or classic Bluetooth paired in the computer
   (Web Serial reaches paired classic Bluetooth printers in Chrome 117 and up on a computer) */
function lbWhy(e,kind){const n=e&&e.name||'',m=String(e&&e.message||'');
 if(n==='SecurityError')return t('lb.eBlocked');
 if(n==='NotFoundError'&&/cancel|no port selected/i.test(m))return t('lb.cancel');
 if(n==='NotFoundError'&&/adapter|unavailable|not available/i.test(m))return t('lb.eOff');
 if(n==='NotFoundError')return kind==='bt'?t('lb.notFound'):t('lb.eNoPort');
 if(n==='NotAllowedError')return t('lb.eDenied');
 return t('lb.fail',{x:esc(m||n)})}
function lbSay(m,ok){const el=document.getElementById('lbMsg');if(!el){toast(m);return}el.className=ok?'small muted':'err';el.innerHTML=m}
async function lbSerialPrint(){const p=postById(QW.post);if(!p)return;if(!navigator.serial){lbSay(t('lb.noSerial'));return}
 let port;try{port=await navigator.serial.requestPort()}catch(e){lbSay(lbWhy(e,'serial'));return}
 lbSay(t('lb.sending'),1);try{await port.open({baudRate:9600});const w=port.writable.getWriter();
  const svg=await new Promise(ok=>{r9WithLogo(()=>ok(lbThSvg(p)))()});const ras=await lbRaster(svg,LB.dots);
  await w.write(new Uint8Array([0x1b,0x40]));for(let i=0;i<ras.length;i+=512){await w.write(ras.slice(i,i+512))}await w.write(new Uint8Array([0x0a,0x0a,0x0a]));
  w.releaseLock();await port.close();log('ev.sticker',{x:p.title});save();toast(t('lb.sent'));closeModal()}catch(e){lbSay(t('lb.fail',{x:esc(String(e&&e.message||e))}));try{await port.close()}catch(x){}}}
async function lbBtPrint(){const p=postById(QW.post);if(!p)return;if(!navigator.bluetooth){lbSay(t('lb.noBt'));return}
 try{if(navigator.bluetooth.getAvailability&&!(await navigator.bluetooth.getAvailability())){lbSay(t('lb.eOff'));return}}catch(e){}
 let dev;try{dev=await navigator.bluetooth.requestDevice({acceptAllDevices:true,optionalServices:LB_SERVICES})}catch(e){lbSay(lbWhy(e,'bt'));return}
 lbSay(t('lb.sending'),1);try{const srv=await dev.gatt.connect();let ch=null;
  for(const sv of await srv.getPrimaryServices()){for(const c of await sv.getCharacteristics()){if(c.properties.writeWithoutResponse||c.properties.write){ch=c;break}}if(ch)break}
  if(!ch){lbSay(t('lb.noChar'));dev.gatt.disconnect();return}
  const svg=await new Promise(ok=>{r9WithLogo(()=>ok(lbThSvg(p)))()});const ras=await lbRaster(svg,LB.dots);
  const data=new Uint8Array(2+ras.length+3);data.set([0x1b,0x40]);data.set(ras,2);data.set([0x0a,0x0a,0x0a],2+ras.length);
  for(let i=0;i<data.length;i+=180){const part=data.slice(i,i+180);if(ch.properties.writeWithoutResponse)await ch.writeValueWithoutResponse(part);else await ch.writeValue(part);await new Promise(r=>setTimeout(r,12))}
  dev.gatt.disconnect();log('ev.sticker',{x:p.title});save();toast(t('lb.sent'));closeModal()}catch(e){lbSay(t('lb.fail',{x:esc(String(e&&e.message||e))}));try{dev.gatt.disconnect()}catch(x){}}}
/* the print button opens the three ways */
function lbMenu(){const p=postById(QW.post);if(!p)return;const svg=qwSvg(p,1);const s=lbSvgSize(svg);const auto=Math.round(QW.size*s.h/s.w);
 openModal(`${ms('print')} ${t('lb.t')}`,()=>`<div class="lbopts">
  <section class="lbopt"><h4>${ms('print')}${t('lb.reg')}</h4><p class="small muted">${t('lb.regH',{n:QW.size})}</p>
   <button class="btn" onclick="closeModal();qwPrint()">${ms('print')}${t('lb.regGo')}</button></section>
  <section class="lbopt"><h4>${ms('receipt_long')}${t('lb.th')}</h4><p class="small muted">${t('lb.thH')}</p>
   <div class="lbsub"><h5>${t('lb.sys')}</h5><p class="small muted">${t('lb.sysH')}</p><label>${t('lb.labelH')}</label>
    <div class="seg">${[0,30,40,50,70].map(v=>`<button type="button" class="${LB.labelH===v?'on':''}" onclick="LB.labelH=${v};renderModal()">${v?t('qrw.mm',{n:v}):t('lb.auto')+' ('+t('qrw.mm',{n:auto})+')'}</button>`).join('')}</div>
    <button class="btn line" onclick="r9WithLogo(lbSysPrint)()">${ms('print')}${t('lb.sysGo')}</button></div>
   <div class="lbsub"><h5>${t('lb.bt')}</h5><p class="small muted">${t('lb.btH')}</p><label>${t('lb.dots')}</label>
    <div class="seg">${[384,576].map(v=>`<button type="button" class="${LB.dots===v?'on':''}" onclick="LB.dots=${v};renderModal()">${t('lb.d'+v)}</button>`).join('')}</div>
    <div class="qw-acts">${navigator.bluetooth?`<button class="btn line" onclick="lbBtPrint()">${ms('bluetooth_searching')}${t('lb.go')}</button>`:''}${navigator.serial?`<button class="btn line" onclick="lbSerialPrint()">${ms('usb')}${t('lb.serial')}</button>`:''}</div>
    <p id="lbMsg" role="status" aria-live="polite"></p>${navigator.bluetooth||navigator.serial?`<p class="small muted">${t('lb.which')}</p>`:`<p class="warnbox">${ms('info',1)}<span>${t('lb.noBt')}</span></p>`}</div></section>
  <section class="lbopt"><h4>${ms('image')}${t('lb.file')}</h4><p class="small muted">${t('lb.fileH')}</p><div class="qw-acts"><button class="btn line" onclick="qwPng()">${ms('download')}${t('qrw.png')}</button><button class="btn line" onclick="qwSvgFile()">${ms('code')}SVG</button></div></section></div>`,null)}
if(typeof qrWizard==='function'){const _qz=qrWizard;qrWizard=function(){return _qz().replace(/onclick="qwPrint\(\)"/g,'onclick="lbMenu()"')}}
(function(){const s=document.createElement('style');s.textContent=`.lbopts{display:flex;flex-direction:column;gap:12px}.lbopt{border:1px solid var(--line);border-radius:14px;padding:14px;background:var(--soft)}
.lbopt h4{display:flex;align-items:center;gap:8px;font-size:15px;margin:0 0 4px}.lbopt h4 .ms{color:var(--primary)}.lbopt .seg{margin:4px 0 10px}.lbopt>.btn{margin-top:2px}.lbsub{border-top:1px solid var(--line);margin-top:12px;padding-top:12px}.lbsub h5{font-size:14px;margin:0 0 2px}.lbsub .seg{margin:4px 0 10px}`;document.head.appendChild(s)})();
