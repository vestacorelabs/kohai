import re
FEM={'מציג':'מציגה','בודק':'בודקת','יוצר':'יוצרת','מראה':'מראה','עורך':'עורכת','שולח':'שולחת','מוסיף':'מוסיפה','מגדיר':'מגדירה','מקטין':'מקטינה','נועל':'נועלת'}
lat=re.compile(r'^[A-Za-z0-9/\-~.\[]')
def fix(t):
    if not t or not lat.match(t): return t
    m=re.match(r'^(.+?) ('+'|'.join(FEM)+r')\b',t)
    if m and len(m.group(1))<60: return 'הפקודה '+m.group(1)+' '+FEM[m.group(2)]+t[m.end():]
    return None
