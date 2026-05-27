const mysql = require('mysql2');
const c = mysql.createConnection({ host: 'localhost', user: 'root', password: 'liu317228', database: 'logistics_db' });
c.query("SELECT id, order_no, sender_address, receiver_address, sender_lng, sender_lat, receiver_lng, receiver_lat, status FROM t_order WHERE order_no='ORD1777281889815' LIMIT 1", (e, r) => {
  if (e) { console.error(e); c.end(); return; }
  console.log(JSON.stringify(r, null, 2));
  c.end();
});