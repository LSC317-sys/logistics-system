const http = require('http');

function login() {
  return new Promise((resolve) => {
    const body = JSON.stringify({ username: 'admin', password: 'admin123' });
    const req = http.request({ hostname: 'localhost', port: 8080, path: '/api/auth/login', method: 'POST', headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) } }, (res) => {
      let data = '';
      res.on('data', d => data += d);
      res.on('end', () => resolve(JSON.parse(data)));
    });
    req.write(body);
    req.end();
  });
}

function geocode(token) {
  return new Promise((resolve) => {
    const body = JSON.stringify({ senderLng: 114.31, senderLat: 30.52, receiverLng: 115.05, receiverLat: 30.20 });
    const req = http.request({ hostname: 'localhost', port: 8080, path: '/api/orders/34/geocode', method: 'PUT', headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body), 'Authorization': token } }, (res) => {
      let data = '';
      res.on('data', d => data += d);
      res.on('end', () => resolve({ status: res.statusCode, body: data }));
    });
    req.on('error', e => resolve({ status: 'error', body: e.message }));
    req.write(body);
    req.end();
  });
}

function preview(token) {
  return new Promise((resolve) => {
    const req = http.request({ hostname: 'localhost', port: 8080, path: '/api/dispatch/preview/34', method: 'POST', headers: { 'Authorization': token } }, (res) => {
      let data = '';
      res.on('data', d => data += d);
      res.on('end', () => resolve({ status: res.statusCode, body: data }));
    });
    req.on('error', e => resolve({ status: 'error', body: e.message }));
    req.end();
  });
}

(async () => {
  const loginRes = await login();
  const token = loginRes.data;
  console.log('Login OK, token:', token ? token.substring(0, 30) + '...' : 'EMPTY');
  
  const geoRes = await geocode(token);
  console.log('Geocode:', geoRes.status, geoRes.body);
  
  const prevRes = await preview(token);
  console.log('Preview:', prevRes.status, prevRes.body);
})();