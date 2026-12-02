import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8083';
const API_KEY = __ENV.API_KEY;
const TOKEN = __ENV.TOKEN;

export const options = {
  stages: [
    { duration: '1m', target: 50 }, 
    { duration: '2m', target: 100 },
    { duration: '2m', target: 200 },
    { duration: '2m', target: 400 },
    { duration: '2m', target: 600 },   
    { duration: '1m', target: 0 },    
  ],
  thresholds: {
    http_req_failed: [{ threshold: 'rate<0.20', abortOnFail: true, delayAbortEval: '30s' }],
    'http_req_duration{name:internal-gerai}': ['p(95)<1000'],
    'http_req_duration{name:produk}': ['p(95)<1500'],
    'http_req_duration{name:dashboard}': ['p(95)<3000'],
  },
};

export default function () {
  const opt = (name, headers) => ({ headers, tags: { name }, timeout: '10s' });

  const r1 = http.get(`${BASE}/api/internal/gerai`, opt('internal-gerai', { 'X-API-KEY': API_KEY }));
  const r2 = http.get(`${BASE}/api/produk`, opt('produk', { Authorization: `Bearer ${TOKEN}` }));
  const r3 = http.get(`${BASE}/api/dashboard`, opt('dashboard', { Authorization: `Bearer ${TOKEN}` }));

  check(r1, { 'gerai 200': (r) => r.status === 200 });
  check(r2, { 'produk 200': (r) => r.status === 200 });
  check(r3, { 'dashboard 200': (r) => r.status === 200 });
}