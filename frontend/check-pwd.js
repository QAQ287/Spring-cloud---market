const bcrypt = require('bcryptjs');
const hash = '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy';
console.log('compare 123456:', bcrypt.compareSync('123456', hash));
console.log('new hash for 123456:', bcrypt.hashSync('123456', 10));
