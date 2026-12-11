// Pokédex Binder sync server — personal use only.
// Needs Node.js 18 or newer. No npm packages.
// Start: node server.js   (or double-click start-sync-server.bat)
// First start creates config.json with a random sync key; type that key into the app (Settings → Sync).
'use strict';
const http = require('http'), fs = require('fs'), path = require('path'), crypto = require('crypto');

const DIR = __dirname;
const DATA = path.join(DIR, 'data'), PICS = path.join(DATA, 'pics'), HIST = path.join(DATA, 'history');
const CFG_FILE = path.join(DIR, 'config.json'), STATE_FILE = path.join(DATA, 'state.json');
fs.mkdirSync(PICS, { recursive: true });
fs.mkdirSync(HIST, { recursive: true });

let cfg = {};
try { cfg = JSON.parse(fs.readFileSync(CFG_FILE, 'utf8')); } catch (e) {}
if (!cfg.token) cfg.token = crypto.randomBytes(18).toString('base64url');
cfg.port = cfg.port || 8787;
cfg.keepHistory = cfg.keepHistory || 100; // how many old copies of your binders to keep in data/history
fs.writeFileSync(CFG_FILE, JSON.stringify(cfg, null, 2));

let state = { rev: 0, doc: null, pics: {} };
try { state = JSON.parse(fs.readFileSync(STATE_FILE, 'utf8')); } catch (e) {}

function writeAtomic(file, data) { const t = file + '.tmp'; fs.writeFileSync(t, data); fs.renameSync(t, file); }

function saveState() {
  const json = JSON.stringify(state);
  writeAtomic(STATE_FILE, json);
  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  fs.writeFileSync(path.join(HIST, `state-${String(state.rev).padStart(7, '0')}-${stamp}.json`), json);
  const old = fs.readdirSync(HIST).filter(n => n.endsWith('.json')).sort();
  old.slice(0, Math.max(0, old.length - cfg.keepHistory)).forEach(n => { try { fs.unlinkSync(path.join(HIST, n)); } catch (e) {} });
}

const picFile = k => path.join(PICS, crypto.createHash('sha1').update(k).digest('hex') + '.jpg');
const sameKey = (a, b) => { a = Buffer.from(String(a || '')); b = Buffer.from(String(b || '')); return a.length === b.length && crypto.timingSafeEqual(a, b); };
const log = (...a) => console.log(new Date().toLocaleString(), ...a);

function send(res, code, body, type) {
  res.writeHead(code, {
    'Content-Type': type || 'application/json',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Authorization, Content-Type',
    'Access-Control-Allow-Methods': 'GET, POST, PUT, OPTIONS',
    'Cache-Control': 'no-store'
  });
  res.end(typeof body === 'string' || Buffer.isBuffer(body) ? body : JSON.stringify(body));
}

function readBody(req, max) {
  return new Promise((ok, bad) => {
    const parts = []; let n = 0;
    req.on('data', c => { n += c.length; if (n > max) { bad(new Error('too big')); req.destroy(); } else parts.push(c); });
    req.on('end', () => ok(Buffer.concat(parts)));
    req.on('error', bad);
  });
}

http.createServer(async (req, res) => {
  try {
    const u = new URL(req.url, 'http://local');
    if (req.method === 'OPTIONS') return send(res, 204, '');
    if (u.pathname === '/api/ping') return send(res, 200, { app: 'dexbinder-sync' });

    // Open the binder in a browser at http://<server>:<port>/ (uses index.html next to this file, or the one in the folder above)
    if (req.method === 'GET' && (u.pathname === '/' || u.pathname === '/index.html')) {
      const f = [path.join(DIR, 'index.html'), path.join(DIR, '..', 'index.html')].find(x => fs.existsSync(x));
      if (f) return send(res, 200, fs.readFileSync(f), 'text/html; charset=utf-8');
      return send(res, 404, 'Put index.html next to server.js to use the binder in a browser.', 'text/plain');
    }
    if (!u.pathname.startsWith('/api/')) return send(res, 404, { error: 'not found' });

    const key = (req.headers.authorization || '').replace(/^Bearer\s+/i, '');
    if (!sameKey(key, cfg.token)) return send(res, 401, { error: 'wrong sync key' });

    if (u.pathname === '/api/rev' && req.method === 'GET') return send(res, 200, { rev: state.rev });
    if (u.pathname === '/api/state' && req.method === 'GET') return send(res, 200, state);

    if (u.pathname === '/api/state' && req.method === 'POST') {
      const b = JSON.parse((await readBody(req, 50e6)).toString('utf8'));
      if (b.baseRev !== state.rev) return send(res, 409, { error: 'changed on another device', rev: state.rev });
      if (!b.doc || typeof b.doc !== 'object' || !b.pics || typeof b.pics !== 'object') return send(res, 400, { error: 'bad data' });
      state = { rev: state.rev + 1, doc: b.doc, pics: b.pics, at: new Date().toISOString() };
      saveState();
      for (const k in state.pics) if (state.pics[k] && state.pics[k].del) { try { fs.unlinkSync(picFile(k)); } catch (e) {} }
      log('saved revision', state.rev, 'from', req.socket.remoteAddress);
      return send(res, 200, { rev: state.rev });
    }

    if (u.pathname === '/api/pic') {
      const k = u.searchParams.get('k') || '';
      if (!k || k.length > 200) return send(res, 400, { error: 'bad picture key' });
      if (req.method === 'GET') {
        const f = picFile(k);
        if (!fs.existsSync(f)) return send(res, 404, { error: 'no picture' });
        return send(res, 200, fs.readFileSync(f), 'image/jpeg');
      }
      if (req.method === 'PUT') {
        const d = await readBody(req, 20e6);
        if (!d.length) return send(res, 400, { error: 'empty picture' });
        writeAtomic(picFile(k), d);
        return send(res, 200, { ok: true });
      }
    }
    send(res, 404, { error: 'not found' });
  } catch (e) {
    send(res, 500, { error: String((e && e.message) || e) });
  }
}).listen(cfg.port, '0.0.0.0', () => {
  log(`Pokédex Binder sync server on port ${cfg.port} (revision ${state.rev}).`);
  log(`Sync key: ${cfg.token}`);
});
