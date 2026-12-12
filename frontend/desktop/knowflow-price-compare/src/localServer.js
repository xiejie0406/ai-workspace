const http = require('http');

function readJson(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    req.on('data', (chunk) => chunks.push(chunk));
    req.on('end', () => {
      if (chunks.length === 0) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      } catch (error) {
        reject(new Error('Invalid JSON body'));
      }
    });
    req.on('error', reject);
  });
}

function sendJson(res, statusCode, body) {
  res.writeHead(statusCode, {
    'content-type': 'application/json; charset=utf-8',
    'access-control-allow-origin': process.env.KNOWFLOW_WEB_ORIGIN || 'http://127.0.0.1:5173',
    'access-control-allow-headers': 'content-type,x-agent-token',
    'access-control-allow-methods': 'GET,POST,OPTIONS'
  });
  res.end(JSON.stringify(body));
}

function createControlServer(service, options) {
  if (!options.token || options.token.length < 16) throw new Error('PRICE_AGENT_TOKEN must be explicitly configured with at least 16 characters');
  if (!['127.0.0.1', 'localhost', '::1'].includes(options.host)) throw new Error('Local agent must bind to loopback');
  const server = http.createServer(async (req, res) => {
    try {
      if (req.method === 'OPTIONS') {
        sendJson(res, 204, {});
        return;
      }

      if (req.headers['x-agent-token'] !== options.token) {
        sendJson(res, 401, { ok: false, message: 'Unauthorized local agent request' });
        return;
      }

      if (req.url === '/api/health' && req.method === 'GET') {
        sendJson(res, 200, await service.health());
        return;
      }

      if (req.url === '/api/compare' && req.method === 'POST') {
        const token = req.headers['x-agent-token'];
        if (options.token && token !== options.token) {
          sendJson(res, 401, { ok: false, message: 'Unauthorized local agent request' });
          return;
        }
        const request = await readJson(req);
        sendJson(res, 200, await service.compare(request));
        return;
      }

      sendJson(res, 404, { ok: false, message: 'Not found' });
    } catch (error) {
      sendJson(res, 500, { ok: false, message: error.message || String(error) });
    }
  });

  server.listen(options.port, options.host, () => {
    console.log(`Price compare local control server listening on http://${options.host}:${options.port}`);
  });

  return server;
}

module.exports = { createControlServer };
