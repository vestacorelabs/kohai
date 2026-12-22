"""The sign-in code from the test inbox (/tmp/smtp.log), when the server asks for one."""
import re, time, email
from email import policy

def code_for(addr, after=0):
    for _ in range(40):
        raw = open('/tmp/smtp.log', encoding='utf-8', errors='replace').read().split('\n----\n')
        for m in reversed(raw[after:] if after else raw):
            if not m.strip():
                continue
            msg = email.message_from_string(m, policy=policy.default)
            if addr.lower() not in str(msg.get('To', '')).lower():
                continue
            body = msg.get_body(('plain', 'html'))
            txt = body.get_content() if body else m
            c = re.search(r'(?<!\d)(\d{6})(?!\d)', txt)
            if c:
                return c.group(1)
        time.sleep(0.5)
    return None

def count():
    return len(open('/tmp/smtp.log', encoding='utf-8', errors='replace').read().split('\n----\n'))

def mfa(pg, user, domain='test.example'):
    if not pg.query_selector('#mfaC'):
        return
    addr = user + '@' + domain if '@' not in user else user
    if user == 'admin':
        addr = pg.evaluate("''") or ADMIN_MAIL
    c = code_for(addr)
    if not c:
        raise Exception(f'no sign-in code email for {addr}')
    pg.fill('#mfaC', c); pg.evaluate("doMfa()")
    pg.wait_for_timeout(1500)

ADMIN_MAIL = 'admin@kohai.example'
