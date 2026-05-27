const http = require('http');

function login() {
  return new Promise((resolve) => {
    const body = JSON.stringify({ username: 'admin', password: 'admin123' });
    const req = http.request({ hostname: 'localhost', port: 8080, path: '/api/auth/login', method: 'POST', headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) } }, (res) => {
      let data = '';
      res.on('data', d => data += d);
      res.on('end', () => resolve({ status: res.statusCode, body: JSON.parse(data) }));
    });
    req.write(body);
    req.end();
  });
}

(async () => {
  const res = await login();
  console.log('Login status:', res.status);
  console.log('Login body:', JSON.stringify(res.body));
  const token = res.body?.data;
  console.log('Token:', token ? token.substring(0, 30) + '...' : 'EMPTY');

  if (!token) return;

  function req(path, method, token) {
    return new Promise((resolve) => {
      const req = http.request({ hostname: 'localhost', port: 8080, path, method, headers: { 'Authorization': token } }, (res) => {
        let data = '';
        res.on('data', d => data += d);
        res.on('end', () => resolve({ status: res.statusCode, body: data }));
      });
      req.on('error', e => resolve({ status: 'error', body: e.message }));
      req.end();
    });
  }

  const geoRes = await req('/api/orders/34/geocode', 'PUT', token);
  console.log('Geocode:', geoRes.status, geoRes.body.substring(0, 300));

  const prevRes = await req('/api/dispatch/preview/34', 'POST', token);
  console.log('Preview:', prevRes.status, prevRes.body.substring(0, 500));
})();