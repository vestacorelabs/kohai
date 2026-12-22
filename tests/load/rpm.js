// About 100,000 requests in one minute (1,700 a second) from people who are signed in:
// 7 of 10 are the background check for changes, 2 the health check, 1 a full download of the data.
//   node tests/load/rpm.js http://127.0.0.1:8611 /tmp/rpm.json [seconds] [rate]
const autocannon = require(process.env.AUTOCANNON || 'autocannon');
const [url, file, secs = '60', rate = '1700'] = process.argv.slice(2);
const people = JSON.parse(require('fs').readFileSync(file, 'utf8'));
const requests = [];
for (let i = 0; i < 10; i++) {
  const p = people[i % people.length];
  const h = { cookie: p.cookie, 'x-kohai-poll': '1' };
  requests.push(i === 9 ? { method: 'GET', path: '/api/state', headers: h }
    : i >= 7 ? { method: 'GET', path: '/api/health' }
    : { method: 'GET', path: `/api/state?have=${p.v}`, headers: h });
}
autocannon({ url, connections: 100, duration: +secs, overallRate: +rate, requests, timeout: 10 }, (err, r) => {
  if (err) { console.error(err); process.exit(1); }
  const codes = {}; for (const k of ['1xx', '2xx', '3xx', '4xx', '5xx']) codes[k] = r[k];
  console.log(JSON.stringify({ requests: r.requests.total, perSec: r.requests.average, latency_ms: { p50: r.latency.p50, p90: r.latency.p90, p99: r.latency.p99, max: r.latency.max },
    codes, non2xx: r.non2xx, errors: r.errors, timeouts: r.timeouts, MB: +(r.throughput.total / 1048576).toFixed(1) }, null, 1));
});
