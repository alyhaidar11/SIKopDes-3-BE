import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8083';
const API_KEY = __ENV.API_KEY;
const TOKEN = __ENV.TOKEN;

export const options = {
  stages: [
    { duration: '30s', target: 10 },
    { duration: '1m', target: 50 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

export default function () {
  const key = { headers: { 'X-API-KEY': API_KEY }, tags: { name: 'internal-gerai' } };
  const jwt = (name) => ({ headers: { Authorization: `Bearer ${TOKEN}` }, tags: { name } });

  check(http.get(`${BASE}/api/internal/gerai`, key), { 'gerai 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/api/produk`, jwt('produk')), { 'produk 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/api/dashboard`, jwt('dashboard')), { 'dashboard 200': (r) => r.status === 200 });

  sleep(1);
}