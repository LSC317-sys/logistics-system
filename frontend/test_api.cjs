const http = require('http');

function request(method, path) {
  return new Promise((resolve) => {
    const options = { hostname: 'localhost', port: 8080, path, method };
    const req = http.request(options, (res) => {
      let data = '';
      res.on('data', d => data += d);
      res.on('end', () => resolve(data));
    });
    req.on('error', e => resolve('ERROR: ' + e.message));
    req.end();
  });
}

(async () => {
  // Test geocode directly
  const body = JSON.stringify({ address: '湖北武汉黄坡区盘龙城公司' });
  const options = {
    hostname: 'localhost', port: 8080, path: '/api/orders/34/geocode',
    method: 'PUT', headers: { 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(body) }
  };
  const req = http.request(options, (res) => {
    let data = '';
    res.on('data', d => data += d);
    res.on('end', () => {
      console.log('GEOCODE PUT status:', res.statusCode);
      console.log('Response:', data);
    });
  });
  req.write(body);
  req.end();
})();