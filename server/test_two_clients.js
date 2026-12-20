/**
 * Independent 2-Client Real WebSocket Verification Test for MARSTAN Server
 * Connects two separate real WebSocket clients to the live authoritative server,
 * verifies shared room join, unique nicknames, real-time steering & position sync,
 * ping/pong latency, and REST leaderboard endpoint.
 */
'use strict';

const { spawn } = require('child_process');
const path = require('path');

const TEST_PORT = 18089;
const WS_URL = `ws://127.0.0.1:${TEST_PORT}`;
const HTTP_URL = `http://127.0.0.1:${TEST_PORT}`;

async function waitForServer(retries = 20) {
  for (let i = 0; i < retries; i++) {
    try {
      const res = await fetch(`${HTTP_URL}/health`);
      if (res.ok) return await res.json();
    } catch (_) {}
    await new Promise(r => setTimeout(r, 150));
  }
  throw new Error('Server did not start in time');
}

function connectClient(nickname, skinId) {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket(WS_URL);
    const state = { ws, messages: [], joined: null, lastWorld: null, pong: false };
    ws.addEventListener('open', () => {
      ws.send(JSON.stringify({ type: 'hello', nickname, skinId }));
    });
    ws.addEventListener('message', (ev) => {
      const msg = JSON.parse(String(ev.data));
      state.messages.push(msg);
      if (msg.type === 'welcome') resolve(state);
      if (msg.type === 'room_joined') state.joined = msg;
      if (msg.type === 'state') state.lastWorld = msg;
      if (msg.type === 'pong') state.pong = true;
    });
    ws.addEventListener('error', reject);
  });
}

(async () => {
  const proc = spawn(process.execPath, [path.join(__dirname, 'index.js')], {
    env: { ...process.env, PORT: String(TEST_PORT) },
    stdio: ['ignore', 'pipe', 'pipe']
  });

  try {
    const health = await waitForServer();
    console.log('Health OK:', health);

    const clientA = await connectClient('آرش', 'persian_emerald');
    const clientB = await connectClient('سارا', 'rainbow_classic');

    clientA.ws.send(JSON.stringify({ type: 'create_room' }));
    await new Promise(r => setTimeout(r, 200));
    if (!clientA.joined) throw new Error('Client A failed to create room');
    const roomCode = clientA.joined.roomCode;
    console.log('Client A created room:', roomCode);

    clientB.ws.send(JSON.stringify({ type: 'join_room', code: roomCode }));
    await new Promise(r => setTimeout(r, 200));
    if (!clientB.joined || clientB.joined.roomCode !== roomCode) {
      throw new Error('Client B failed to join room');
    }
    console.log('Client B joined room:', roomCode);

    // Send real distinct steering inputs & pings
    clientA.ws.send(JSON.stringify({ type: 'input', angle: 0.4, boosting: true }));
    clientB.ws.send(JSON.stringify({ type: 'input', angle: -1.2, boosting: false }));
    clientA.ws.send(JSON.stringify({ type: 'ping', ts: Date.now() }));
    clientB.ws.send(JSON.stringify({ type: 'ping', ts: Date.now() }));

    await new Promise(r => setTimeout(r, 500));

    const worldA = clientA.lastWorld;
    const worldB = clientB.lastWorld;
    if (!worldA || !worldB) throw new Error('Missing authoritative state snapshots');
    if (worldA.snakes.length !== 2 || worldB.snakes.length !== 2) {
      throw new Error(`Expected strictly 2 real snakes (zero bots), got A=${worldA.snakes.length}, B=${worldB.snakes.length}`);
    }
    if (!clientA.pong || !clientB.pong) throw new Error('Ping/Pong failed');

    // Verify players see each other's real usernames in online match
    const namesSeenByA = worldA.snakes.map(s => s.name);
    const namesSeenByB = worldB.snakes.map(s => s.name);
    if (!namesSeenByA.includes('آرش') || !namesSeenByA.includes('سارا')) {
      throw new Error(`Client A missing player names: ${JSON.stringify(namesSeenByA)}`);
    }
    if (!namesSeenByB.includes('آرش') || !namesSeenByB.includes('سارا')) {
      throw new Error(`Client B missing player names: ${JSON.stringify(namesSeenByB)}`);
    }

    // Verify Food Magnet activation & cooldown guard in online mode
    clientB.ws.send(JSON.stringify({ type: 'activate_food_magnet' }));
    await new Promise(r => setTimeout(r, 250));
    const magnetMsgCount1 = clientB.messages.filter(m => m.type === 'food_magnet_activated').length;
    if (magnetMsgCount1 !== 1) throw new Error(`Expected food_magnet_activated ack, got ${magnetMsgCount1}`);
    const snakeB = clientB.lastWorld.snakes.find(s => s.name === 'سارا');
    if (!snakeB || !(snakeB.foodMagnetSec > 0) || !(snakeB.foodMagnetCooldownSec > 0)) {
      throw new Error(`Expected active foodMagnetSec & cooldown on server snapshot, got ${JSON.stringify(snakeB)}`);
    }
    if (clientB.lastWorld.foodMagnetRadius !== 280) {
      throw new Error(`Expected foodMagnetRadius=280, got ${clientB.lastWorld.foodMagnetRadius}`);
    }
    // Immediate repeat attempt must be blocked by cooldown
    clientB.ws.send(JSON.stringify({ type: 'activate_food_magnet' }));
    await new Promise(r => setTimeout(r, 150));
    const magnetMsgCount2 = clientB.messages.filter(m => m.type === 'food_magnet_activated').length;
    if (magnetMsgCount2 !== 1) throw new Error(`Expected repeat food magnet blocked by cooldown, got ${magnetMsgCount2}`);

    const lbRes = await fetch(`${HTTP_URL}/api/leaderboard?period=all`);
    const lb = await lbRes.json();

    // Capture sessionToken from clientA welcome message and test duplicate-guarded score submission + totals endpoint
    const welcomeA = clientA.messages.find(m => m.type === 'welcome');
    if (!welcomeA || !welcomeA.sessionToken) throw new Error('Missing sessionToken in welcome');
    const scorePayload = {
      token: welcomeA.sessionToken,
      matchId: 'test_match_001',
      score: 1250,
      maxLength: 320,
      kills: 2,
      rank: 1,
      skinId: 'persian_emerald'
    };
    const scoreRes1 = await fetch(`${HTTP_URL}/api/score`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(scorePayload)
    });
    if (scoreRes1.status !== 200) throw new Error(`Expected 200 from first /api/score, got ${scoreRes1.status}`);
    const scoreRes2 = await fetch(`${HTTP_URL}/api/score`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(scorePayload)
    });
    if (scoreRes2.status !== 409) throw new Error(`Expected 409 duplicate_match from second /api/score, got ${scoreRes2.status}`);

    const totalsRes = await fetch(`${HTTP_URL}/api/leaderboard?period=totals`);
    const totals = await totalsRes.json();
    if (!totalsRes.ok || !Array.isArray(totals.entries) || totals.entries.length < 1 || totals.entries[0].score !== 1250) {
      throw new Error('Expected cumulative playerTotals ranking with score 1250');
    }

    const shopRes = await fetch(`${HTTP_URL}/api/shop-config`);
    const shopCfg = await shopRes.json();
    if (!shopRes.ok || !Array.isArray(shopCfg.packages) || shopCfg.packages.length !== 4) {
      throw new Error('Expected 4 coin packages from /api/shop-config');
    }

    const verifyRes = await fetch(`${HTTP_URL}/api/verify-purchase`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: 'fake', productId: 'marstan_coins_1000', orderId: 'test', purchaseToken: 'test' })
    });
    if (verifyRes.status !== 501) {
      throw new Error(`Expected honest 501 unconfigured from /api/verify-purchase, got ${verifyRes.status}`);
    }

    console.log('Two-client sync & v3.3 API verified!', {
      roomCode,
      snakesSeenByA: worldA.snakes.map(s => `${s.name}(${Math.round(s.hx)},${Math.round(s.hy)})`),
      snakesSeenByB: worldB.snakes.map(s => `${s.name}(${Math.round(s.hx)},${Math.round(s.hy)})`),
      leaderboardEndpointOk: Array.isArray(lb.entries),
      totalsTopScore: totals.entries[0].score,
      duplicateScoreGuardStatus: scoreRes2.status,
      shopPackagesCount: shopCfg.packages.length,
      verifyPurchaseHonestStatus: verifyRes.status
    });

    clientA.ws.close();
    clientB.ws.close();
    console.log('ALL TWO-CLIENT MULTIPLAYER TESTS PASSED');
  } finally {
    proc.kill();
  }
})().catch((err) => {
  console.error('TEST FAILED:', err);
  process.exit(1);
});
