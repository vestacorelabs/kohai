import asyncio, sys
from aiosmtpd.controller import Controller
LOG=sys.argv[1]; PORT=int(sys.argv[2])
class H:
    async def handle_DATA(self, server, session, envelope):
        with open(LOG,'a',encoding='utf-8') as f: f.write(envelope.content.decode('utf-8','replace')+'\n----\n')
        return '250 OK'
c=Controller(H(),hostname='127.0.0.1',port=PORT); c.start()
import time
while True: time.sleep(3600)
