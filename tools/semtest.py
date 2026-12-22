"""The 62 search queries of the meaning search, against a running server with the demo data and the it-field pack.
KOHAI_URL (default http://127.0.0.1:8611), KOHAI_USER (default admin), KOHAI_PASS."""
import os

import httpx


class api:  # noqa: N801  a sign-in to the running server
    @staticmethod
    def login():
        c = httpx.Client(base_url=os.environ.get("KOHAI_URL", "http://127.0.0.1:8611"), headers={"X-Kohai": "1"}, verify=False)
        c.post("/api/auth/login", json={"username": os.environ.get("KOHAI_USER", "admin"), "password": os.environ["KOHAI_PASS"]}).raise_for_status()
        return c


P='pk-it-field-'
T=[ # query, acceptable ids
 ('ip',[ 'g1',P+'ipconfig',P+'apipa']), ('IP',['g1',P+'ipconfig',P+'apipa']), ('כתובת ip',['g1',P+'apipa',P+'ipconfig']),
 ('dhcp',[P+'apipa',P+'ipconfig',P+'nonet']), ('dns',[P+'ipconfig',P+'nonet']), ('rj45',['g2',P+'t568b']),
 ('כבל רשת',[P+'t568b','g2']), ('crimp',['g2',P+'t568b']), ('נוזקה',[P+'malware']), ('virus',[P+'malware']), ('וירוס',[P+'malware']),
 ('ransomware',[P+'malware']), ('כופרה',[P+'malware']), ('printer',['g1',P+'spooler','i2']), ('מדפסת',['g1',P+'spooler','i2']),
 ('password',[P+'adunlock']), ('סיסמה',[P+'adunlock']), ('locked account',[P+'adunlock']), ('משתמש נעול',[P+'adunlock']),
 ('no internet',[P+'nonet',P+'apipa']), ('אין אינטרנט',[P+'nonet',P+'apipa']), ('blue screen',['i1']), ('bsod',['i1']), ('מסך כחול',['i1']),
 ('static electricity',[P+'esd']), ('esd',[P+'esd']), ('map network drive',[P+'mapdrive']), ('כונן רשת',[P+'mapdrive']), ('drive',[P+'mapdrive']),
 ('print queue stuck',[P+'spooler']), ('spooler',[P+'spooler']), ('ticket',[P+'ticket']), ('קריאה',[P+'ticket']),
 ('המחשב לא מתחבר לרשת',[P+'nonet',P+'apipa']), ('user forgot his password',[P+'adunlock']), ('how to crimp a cable',['g2',P+'t568b']),
 ('המדפסת לא מדפיסה',[P+'spooler','g1','i2']), ('card reader not detected',['q1']), ('קורא כרטיסים',['q1']), ('169.254',[P+'apipa']),
 ('apipa',[P+'apipa']), ('ipconfig /all',[P+'ipconfig']), ('network commands cmd',[P+'ipconfig']), ('ad',[P+'adunlock']), ('wifi',[P+'nonet']),
 ('אתר חדש',['f1']),
 ('לחיצת קיסטון באמצעות crimp rj45 והשחלה דרך cat6a',['g2',P+'t568b']), ('keystone לחיצה',['g2',P+'t568b']),
 ('המחשב קיבל 169.254 ואין dhcp',[P+'apipa']), ('לנקות spooler כשהמדפסת תקועה',[P+'spooler']), ('user נעול ב-AD',[P+'adunlock']),
 ('חשד ל-ransomware בעמדה',[P+'malware']), ('ipconfig release renew',[P+'ipconfig']), ('blue screen אחרי driver update',['i1']),
 ('השרת לא עונה ל-ping',[P+'nonet',P+'ipconfig']), ('esd strap לפני פתיחת מחשב',[P+'esd']), ('wifi לא עובד',[P+'nonet']),
 ('דרייבר',['i1']), ('virus',[P+'malware']), ('checklist new site',['f1']), ('shared printer disappears',['i2']), ('מדפסת משותפת',['i2']),
]
c=api.login()
t1=t3=none=0; bad=[]
for q,ok in T:
    r=c.get('/api/sem/search',params={'q':q}).json()['res']; ids=[x[0] for x in r]
    if not ids: none+=1
    if ids[:1] and ids[0] in ok: t1+=1
    if any(i in ok for i in ids[:3]): t3+=1
    else: bad.append((q, ids[:3], [x[1] for x in r[:3]]))
n=len(T); print(f'queries {n}  first {t1}  top3 {t3}  empty {none}')
for b in bad: print('MISS', b)
