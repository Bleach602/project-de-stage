import http from 'k6/http';
import { check, sleep } from 'k6';

const base = __ENV.BASE_URL;
const cookie = __ENV.SESSION_COOKIE;
if (!base || !cookie) throw new Error('BASE_URL et SESSION_COOKIE sont obligatoires');

export const options = {
  scenarios: { status_read: { executor: 'constant-vus', vus: Number(__ENV.VUS || 5),
    duration: __ENV.DURATION || '30s' } },
  thresholds: { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<1000'],
    checks: ['rate>0.99'] }
};

export default function () {
  const response = http.get(base + '/candidat/fiche/etat', {
    headers: { Cookie: cookie, Accept: 'application/json' },
    redirects: 0,
    tags: { endpoint: 'pdf_status' }
  });
  check(response, { 'status 200': r => r.status === 200,
    'JSON': r => (r.headers['Content-Type'] || '').includes('application/json') });
  sleep(2);
}
