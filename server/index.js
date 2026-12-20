/**
 * MARSTAN (مارستان) — Authoritative Real-Time Multiplayer WebSocket Server
 * Zero external dependencies: uses built-in Node.js http, crypto, and fs modules.
 * Run: node server/index.js
 */
'use strict';

const http = require('http');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const PORT = Number(process.env.PORT || 8080);
const ARENA_RADIUS = 8500;
const TICK_HZ = 20;
const TICK_DT = 1 / TICK_HZ;
const MAX_PAYLOAD_BYTES = 16 * 1024;
const MIN_SEGMENTS = 14;
const FOOD_MAGNET_RADIUS = 280;
const FOOD_MAGNET_DURATION_SEC = 7;
const FOOD_MAGNET_COOLDOWN_SEC = 20;
const DATA_DIR = path.join(__dirname, 'data');
const STORE_PATH = path.join(DATA_DIR, 'store.json');

const SKIN_PRICES = {
  persian_emerald: 0, rainbow_classic: 0, red_white_candy: 0, romantic_pink: 0,
  tiger_orange: 440, panda_cute: 480, turquoise_nishapur: 300, sapphire_solid: 320,
  saffron_solid: 360, desert_sand: 400,
  neon_green: 940, shadow_void: 1080, toxic_venom: 1180, mint_breeze: 700,
  coral_viper: 760, sunset_mirage: 820, diamond_mint: 880, jade_lotus: 1000,
  cosmic_galaxy: 1680, fire_inferno: 1840, ice_crystal: 1760, cyber_mecha: 2000,
  electric_storm: 2100, neon_cyber: 1500, lava_core: 1580, matrix_code: 1920, blood_moon: 2180,
  golden_royal: 2800, crystal_prism: 2950, solar_flare: 3150, dragon_jade: 3350, marstan_aurora: 3500,
  // Image 1 (15 reference skins — agreed pricing tiers)
  white_cat_snake: 450, golden_lion_snake: 2950, tiger_beast_snake: 1100, cute_dog_snake: 350, black_ninja_snake: 1750,
  blue_warrior_snake: 900, zombie_snake: 1000, ice_crystal_snake: 3300, fire_dragon_snake: 3500, pink_cat_snake: 500,
  robotic_snake: 2000, green_crocodile_snake: 1600, rainbow_beads_snake: 800, cow_snake: 400, ice_creature_snake: 1650,
  // Image 2 (19 reference skins — agreed pricing tiers)
  cosmic_axolotl_snake: 3400, emerald_heart_worm: 350, shadow_googly_worm: 300, cyan_angry_worm: 400, lime_bigeye_worm: 450,
  flame_black_cat_snake: 1900, cyber_masked_cat_snake: 1050, takoyaki_octopus_snake: 950, storm_husky_snake: 1700, kitsune_white_fox_snake: 3200,
  royal_red_mouse_snake: 2100, warrior_boar_snake: 1150, pixel_blue_cobra_snake: 850, neon_lightbeam_snake: 2900, synthwave_car_snake: 3100,
  fluffy_panda_snake: 750, solar_phoenix_snake: 2200, tropical_macaw_snake: 1800, fluffy_bunny_snake: 500
};

const COIN_PACKAGES = [
  { id: 'pack_1000', productId: 'marstan_coins_1000', titleFa: 'بسته برنزی', coins: 1000, priceToman: 20000, badgeFa: null, stackLevel: 1 },
  { id: 'pack_3000', productId: 'marstan_coins_3000', titleFa: 'بسته نقره‌ای', coins: 3000, priceToman: 45000, badgeFa: 'محبوب', stackLevel: 2 },
  { id: 'pack_7000', productId: 'marstan_coins_7000', titleFa: 'بسته طلایی', coins: 7000, priceToman: 85000, badgeFa: 'پیشنهاد ویژه', stackLevel: 3 },
  { id: 'pack_15000', productId: 'marstan_coins_15000', titleFa: 'بسته سلطنتی', coins: 15000, priceToman: 150000, badgeFa: 'بیشترین ارزش', stackLevel: 4 }
];

const DAILY_REWARDS = [100, 150, 200, 300, 400, 500, 1000];

const FOOD_COLORS = [
  0xFF00F5A0 | 0, 0xFF22D3EE | 0, 0xFFFFD166 | 0, 0xFFFF4D6D | 0,
  0xFFA78BFA | 0, 0xFFFF8C2B | 0, 0xFF7CF29C | 0, 0xFFF472B6 | 0
];
const POWERUP_TYPES = ['SHIELD', 'COIN_MAGNET', 'TURBO_SURGE', 'FOOD_MAGNET', 'INVISIBILITY'];

function utcDayKey() {
  return new Date().toISOString().slice(0, 10);
}

function weekKey() {
  const now = new Date();
  const start = new Date(Date.UTC(now.getUTCFullYear(), 0, 1));
  const diff = Math.floor((now - start) / 86400000);
  const week = Math.ceil((diff + start.getUTCDay() + 1) / 7);
  return `${now.getUTCFullYear()}-W${String(week).padStart(2, '0')}`;
}

function sanitizeNickname(raw) {
  if (typeof raw !== 'string') return 'بازیکن';
  const cleaned = raw.replace(/[\r\n\t<>]/g, '').trim().slice(0, 16);
  return cleaned.length > 0 ? cleaned : 'بازیکن';
}

function normalizeAngle(a) {
  let r = a;
  while (r > Math.PI) r -= Math.PI * 2;
  while (r < -Math.PI) r += Math.PI * 2;
  return r;
}

// Persistent server store (atomic file writes)
function loadStore() {
  try {
    if (!fs.existsSync(DATA_DIR)) fs.mkdirSync(DATA_DIR, { recursive: true });
    if (fs.existsSync(STORE_PATH)) {
      return JSON.parse(fs.readFileSync(STORE_PATH, 'utf8'));
    }
  } catch (_) {}
  return { profiles: {}, globalScores: [], weeklyScores: {}, playerTotals: {} };
}

const store = loadStore();
let storeDirty = false;

function flushStore() {
  if (!storeDirty) return;
  try {
    if (!fs.existsSync(DATA_DIR)) fs.mkdirSync(DATA_DIR, { recursive: true });
    const tmp = STORE_PATH + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(store, null, 2), 'utf8');
    fs.renameSync(tmp, STORE_PATH);
    storeDirty = false;
  } catch (_) {}
}
setInterval(flushStore, 5000).unref();

function getOrCreateProfile(token, nickname) {
  const safeToken = (typeof token === 'string' && /^[a-f0-9]{32}$/i.test(token)) ? token : crypto.randomBytes(16).toString('hex');
  if (!store.profiles[safeToken]) {
    store.profiles[safeToken] = {
      nickname: sanitizeNickname(nickname),
      coins: 300,
      unlockedSkins: [
        'persian_emerald', 'rainbow_classic', 'red_white_candy', 'romantic_pink'
      ],
      claimedMissionsDay: utcDayKey(),
      claimedMissions: [],
      dailyRewardDay: '',
      dailyStreak: 0,
      verifiedOrderIds: [],
      submittedMatchIds: []
    };
    storeDirty = true;
  } else if (nickname) {
    store.profiles[safeToken].nickname = sanitizeNickname(nickname);
    storeDirty = true;
  }
  const p = store.profiles[safeToken];
  if (!Array.isArray(p.submittedMatchIds)) p.submittedMatchIds = [];
  if (p.claimedMissionsDay !== utcDayKey()) {
    p.claimedMissionsDay = utcDayKey();
    p.claimedMissions = [];
    storeDirty = true;
  }
  return { token: safeToken, profile: p };
}

function recordServerScore(nickname, score, maxLength, kills, skinId, token = null, matchId = null, won = false) {
  const safeScore = Math.max(0, Math.floor(score));
  if (safeScore <= 0) return { accepted: false, reason: 'non_positive_score' };
  const safeMatchId = (typeof matchId === 'string' && matchId.trim().length > 0) ? matchId.trim().slice(0, 64) : null;
  if (token && store.profiles[token] && safeMatchId) {
    const p = store.profiles[token];
    if (!Array.isArray(p.submittedMatchIds)) p.submittedMatchIds = [];
    if (p.submittedMatchIds.includes(safeMatchId)) {
      return { accepted: false, reason: 'duplicate_match' };
    }
    p.submittedMatchIds.push(safeMatchId);
    if (p.submittedMatchIds.length > 200) p.submittedMatchIds = p.submittedMatchIds.slice(-200);
  }
  const safeName = sanitizeNickname(nickname);
  const safeLen = Math.max(MIN_SEGMENTS, Math.floor(maxLength));
  const safeKills = Math.max(0, Math.floor(kills));
  const safeSkin = Object.prototype.hasOwnProperty.call(SKIN_PRICES, skinId) ? skinId : 'persian_emerald';
  const entry = {
    nickname: safeName,
    score: safeScore,
    maxLength: safeLen,
    kills: safeKills,
    skinId: safeSkin,
    ts: Date.now()
  };
  store.globalScores.push(entry);
  store.globalScores.sort((a, b) => b.score - a.score);
  store.globalScores = store.globalScores.slice(0, 100);

  const wk = weekKey();
  if (!store.weeklyScores[wk]) store.weeklyScores[wk] = [];
  store.weeklyScores[wk].push(entry);
  store.weeklyScores[wk].sort((a, b) => b.score - a.score);
  store.weeklyScores[wk] = store.weeklyScores[wk].slice(0, 100);

  if (!store.playerTotals || typeof store.playerTotals !== 'object') store.playerTotals = {};
  const totalsKey = token || `nick:${safeName}`;
  const prev = store.playerTotals[totalsKey] || {
    nickname: safeName,
    skinId: safeSkin,
    totalScore: 0,
    totalMatches: 0,
    totalVictories: 0,
    totalKills: 0,
    bestScore: 0,
    bestLength: 0
  };
  store.playerTotals[totalsKey] = {
    nickname: safeName,
    skinId: safeSkin,
    totalScore: prev.totalScore + safeScore,
    totalMatches: prev.totalMatches + 1,
    totalVictories: prev.totalVictories + (won ? 1 : 0),
    totalKills: prev.totalKills + safeKills,
    bestScore: Math.max(prev.bestScore, safeScore),
    bestLength: Math.max(prev.bestLength, safeLen),
    updatedAt: Date.now()
  };
  storeDirty = true;
  return { accepted: true };
}

// --- RFC 6455 Minimal WebSocket Codec ---
function encodeWsFrame(text) {
  const payload = Buffer.from(text, 'utf8');
  const len = payload.length;
  let header;
  if (len < 126) {
    header = Buffer.alloc(2);
    header[0] = 0x81; // FIN + text
    header[1] = len;
  } else if (len < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x81;
    header[1] = 126;
    header.writeUInt16BE(len, 2);
  } else {
    header = Buffer.alloc(10);
    header[0] = 0x81;
    header[1] = 127;
    header.writeBigUInt64BE(BigInt(len), 2);
  }
  return Buffer.concat([header, payload]);
}

function encodePongFrame(data) {
  const len = Math.min(data.length, 125);
  const frame = Buffer.alloc(2 + len);
  frame[0] = 0x8A; // FIN + pong
  frame[1] = len;
  data.copy(frame, 2, 0, len);
  return frame;
}

class WsClient {
  constructor(socket) {
    this.socket = socket;
    this.closed = false;
    this.buf = Buffer.alloc(0);
    this.id = 0;
    this.token = null;
    this.profile = null;
    this.nickname = 'بازیکن';
    this.skinId = 'persian_emerald';
    this.room = null;
    this.lastInputMs = 0;
    this.onMessage = () => {};
    this.onClose = () => {};

    socket.on('data', (chunk) => this._handleData(chunk));
    socket.on('close', () => this._close());
    socket.on('error', () => this._close());
  }

  sendJson(obj) {
    if (this.closed || this.socket.destroyed) return;
    try {
      this.socket.write(encodeWsFrame(JSON.stringify(obj)));
    } catch (_) {
      this._close();
    }
  }

  _handleData(chunk) {
    if (this.buf.length + chunk.length > MAX_PAYLOAD_BYTES * 2) {
      this._close();
      return;
    }
    this.buf = Buffer.concat([this.buf, chunk]);
    while (this.buf.length >= 2) {
      const b0 = this.buf[0];
      const b1 = this.buf[1];
      const opcode = b0 & 0x0F;
      const masked = (b1 & 0x80) !== 0;
      let payloadLen = b1 & 0x7F;
      let offset = 2;

      if (payloadLen === 126) {
        if (this.buf.length < 4) return;
        payloadLen = this.buf.readUInt16BE(2);
        offset = 4;
      } else if (payloadLen === 127) {
        if (this.buf.length < 10) return;
        const bigLen = this.buf.readBigUInt64BE(2);
        if (bigLen > BigInt(MAX_PAYLOAD_BYTES)) { this._close(); return; }
        payloadLen = Number(bigLen);
        offset = 10;
      }

      if (payloadLen > MAX_PAYLOAD_BYTES) { this._close(); return; }
      const totalLen = offset + (masked ? 4 : 0) + payloadLen;
      if (this.buf.length < totalLen) return;

      let maskKey = null;
      if (masked) {
        maskKey = this.buf.subarray(offset, offset + 4);
        offset += 4;
      }
      const payload = Buffer.from(this.buf.subarray(offset, offset + payloadLen));
      this.buf = this.buf.subarray(totalLen);

      if (masked && maskKey) {
        for (let i = 0; i < payload.length; i++) payload[i] ^= maskKey[i & 3];
      }

      if (opcode === 0x08) { this._close(); return; }
      if (opcode === 0x09) {
        if (!this.socket.destroyed) this.socket.write(encodePongFrame(payload));
        continue;
      }
      if (opcode === 0x01) {
        try {
          const msg = JSON.parse(payload.toString('utf8'));
          this.onMessage(msg);
        } catch (_) {}
      }
    }
  }

  _close() {
    if (this.closed) return;
    this.closed = true;
    try { this.socket.destroy(); } catch (_) {}
    this.onClose();
  }
}

// --- Authoritative Multiplayer Room (ZERO fake bots!) ---
class GameRoom {
  constructor(code, isPublic) {
    this.code = code;
    this.isPublic = isPublic;
    this.clients = new Map(); // playerId -> WsClient
    this.snakes = new Map();  // playerId -> snake state
    this.food = [];
    this.coins = [];
    this.powerUps = [];
    this.nextPlayerId = 1;
    this.timeSec = 0;

    this.seedFood(360);
    this.seedCoins(40);
    this.seedPowerUps(8);
  }

  seedFood(count) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const dist = Math.sqrt(Math.random()) * 2200;
      const big = Math.random() < 0.16;
      this.food.push({
        x: Math.cos(ang) * dist,
        y: Math.sin(ang) * dist,
        r: big ? 9 : 5.5,
        v: big ? 3 : 1,
        c: FOOD_COLORS[Math.floor(Math.random() * FOOD_COLORS.length)],
        d: false
      });
    }
  }

  seedCoins(count) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const dist = 150 + Math.sqrt(Math.random()) * 2000;
      this.coins.push({
        x: Math.cos(ang) * dist,
        y: Math.sin(ang) * dist,
        v: Math.random() < 0.25 ? 10 : 5
      });
    }
  }

  seedPowerUps(count) {
    for (let i = 0; i < count; i++) {
      const ang = Math.random() * Math.PI * 2;
      const dist = 220 + Math.sqrt(Math.random()) * 1800;
      this.powerUps.push({
        x: Math.cos(ang) * dist,
        y: Math.sin(ang) * dist,
        t: POWERUP_TYPES[Math.floor(Math.random() * POWERUP_TYPES.length)]
      });
    }
  }

  uniqueNickname(requested) {
    const base = sanitizeNickname(requested);
    const used = new Set([...this.clients.values()].map(c => c.nickname));
    if (!used.has(base)) return base;
    for (let n = 2; n < 99; n++) {
      const candidate = `${base.slice(0, 13)}_${n}`;
      if (!used.has(candidate)) return candidate;
    }
    return base;
  }

  addPlayer(client) {
    if (client.room) client.room.removePlayer(client);
    const id = this.nextPlayerId++;
    client.id = id;
    client.room = this;
    client.nickname = this.uniqueNickname(client.nickname);
    this.clients.set(id, client);

    const ang = Math.random() * Math.PI * 2;
    const dist = 120 + Math.random() * 480;
    const hx = Math.cos(ang) * dist;
    const hy = Math.sin(ang) * dist;
    const startAngle = Math.atan2(-hy, -hx);
    const segX = [];
    const segY = [];
    for (let i = 0; i < 22; i++) {
      segX.push(hx - Math.cos(startAngle) * 7 * i);
      segY.push(hy - Math.sin(startAngle) * 7 * i);
    }

    this.snakes.set(id, {
      id,
      name: client.nickname,
      skinId: client.skinId,
      alive: true,
      hx, hy,
      angle: startAngle,
      targetAngle: startAngle,
      speed: 215,
      score: 0,
      length: 22,
      maxLength: 22,
      boosting: false,
      boostDropAccum: 0,
      shieldSec: 2.5,
      coinMagnetSec: 0,
      turboSec: 0,
      foodMagnetSec: 0,
      foodMagnetCooldownSec: 0,
      invisibilitySec: 0,
      coinsEarned: 0,
      kills: 0,
      segX, segY
    });

    client.sendJson({
      type: 'room_joined',
      roomCode: this.code,
      playerId: id,
      nickname: client.nickname,
      arenaRadius: ARENA_RADIUS,
      playersCount: this.clients.size
    });
  }

  removePlayer(client) {
    if (!this.clients.has(client.id)) return;
    this.clients.delete(client.id);
    this.snakes.delete(client.id);
    client.room = null;
  }

  step() {
    this.timeSec += TICK_DT;
    const activeSnakes = [...this.snakes.values()].filter(s => s.alive);

    // 1. Move snakes authoritatively
    for (const s of activeSnakes) {
      if (s.shieldSec > 0) s.shieldSec = Math.max(0, s.shieldSec - TICK_DT);
      if (s.coinMagnetSec > 0) s.coinMagnetSec = Math.max(0, s.coinMagnetSec - TICK_DT);
      if (s.turboSec > 0) s.turboSec = Math.max(0, s.turboSec - TICK_DT);
      if (s.foodMagnetSec > 0) s.foodMagnetSec = Math.max(0, s.foodMagnetSec - TICK_DT);
      if (s.foodMagnetCooldownSec > 0) s.foodMagnetCooldownSec = Math.max(0, s.foodMagnetCooldownSec - TICK_DT);
      if (s.invisibilitySec > 0) s.invisibilitySec = Math.max(0, s.invisibilitySec - TICK_DT);

      const diff = normalizeAngle(s.targetAngle - s.angle);
      const maxTurn = 4.9 * TICK_DT;
      s.angle = normalizeAngle(s.angle + Math.max(-maxTurn, Math.min(maxTurn, diff)));

      const actuallyBoosting = (s.boosting || s.turboSec > 0) && (s.turboSec > 0 || s.length > MIN_SEGMENTS + 2);
      const targetSpeed = s.turboSec > 0 ? 450 : (actuallyBoosting ? 390 : 215);
      s.speed += (targetSpeed - s.speed) * 0.35;
      s.hx += Math.cos(s.angle) * s.speed * TICK_DT;
      s.hy += Math.sin(s.angle) * s.speed * TICK_DT;

      if (actuallyBoosting && s.turboSec <= 0) {
        s.length = Math.max(MIN_SEGMENTS, s.length - 4.8 * TICK_DT);
        s.score = Math.max(0, s.score - 8 * TICK_DT);
      }

      const desiredCount = Math.min(350, Math.floor(s.length));
      s.segX[0] = s.hx; s.segY[0] = s.hy;
      while (s.segX.length < desiredCount) {
        const last = s.segX.length - 1;
        s.segX.push(s.segX[last]); s.segY.push(s.segY[last]);
      }
      if (s.segX.length > desiredCount) {
        s.segX.length = desiredCount; s.segY.length = desiredCount;
      }
      const spacing = 7.2;
      for (let i = 1; i < s.segX.length; i++) {
        const dx = s.segX[i] - s.segX[i - 1];
        const dy = s.segY[i] - s.segY[i - 1];
        const d = Math.hypot(dx, dy);
        if (d > spacing) {
          s.segX[i] = s.segX[i - 1] + (dx / d) * spacing;
          s.segY[i] = s.segY[i - 1] + (dy / d) * spacing;
        }
      }
      if (s.segX.length > s.maxLength) s.maxLength = s.segX.length;
    }

    // 2. Real player-vs-player collisions & arena boundary
    for (const s of activeSnakes) {
      if (!s.alive) continue;
      if (Math.hypot(s.hx, s.hy) >= ARENA_RADIUS - 20) {
        this._killSnake(s, null);
        continue;
      }
      if (s.shieldSec > 0) continue;

      outer: for (const other of activeSnakes) {
        if (!other.alive || other.id === s.id) continue;
        for (let i = 0; i < other.segX.length; i += 2) {
          const dx = s.hx - other.segX[i];
          const dy = s.hy - other.segY[i];
          if (dx * dx + dy * dy < 22 * 22) {
            this._killSnake(s, other);
            break outer;
          }
        }
      }
    }

    // 3. Food (with smooth Food Magnet attraction), Coin & Power-Up collection
    for (let i = this.food.length - 1; i >= 0; i--) {
      const f = this.food[i];
      let eaten = false;
      for (const s of activeSnakes) {
        if (!s.alive) continue;
        const dx = s.hx - f.x; const dy = s.hy - f.y;
        const r = f.r + 19;
        const dSq = dx * dx + dy * dy;
        if (dSq <= r * r) {
          s.score += f.v * (f.d ? 4 : 2);
          s.length = Math.min(350, s.length + f.v * 0.45);
          this.food.splice(i, 1);
          eaten = true;
          break;
        }
        if (s.foodMagnetSec > 0) {
          const magnetR = FOOD_MAGNET_RADIUS + 18;
          if (dSq <= magnetR * magnetR && dSq > 1) {
            const d = Math.sqrt(dSq);
            const pull = 440 * (1 - d / magnetR) + 120;
            f.x += (dx / d) * pull * TICK_DT;
            f.y += (dy / d) * pull * TICK_DT;
          }
        }
      }
      if (eaten) continue;
    }
    if (this.food.length < 340) this.seedFood(340 - this.food.length);

    for (let i = this.coins.length - 1; i >= 0; i--) {
      const c = this.coins[i];
      for (const s of activeSnakes) {
        if (!s.alive) continue;
        const dx = s.hx - c.x; const dy = s.hy - c.y;
        if (dx * dx + dy * dy <= 28 * 28) {
          s.coinsEarned += c.v;
          this.coins.splice(i, 1);
          break;
        }
      }
    }
    if (this.coins.length < 35) this.seedCoins(5);

    for (let i = this.powerUps.length - 1; i >= 0; i--) {
      const p = this.powerUps[i];
      for (const s of activeSnakes) {
        if (!s.alive) continue;
        const dx = s.hx - p.x; const dy = s.hy - p.y;
        if (dx * dx + dy * dy <= 34 * 34) {
          if (p.t === 'SHIELD') s.shieldSec = 8;
          else if (p.t === 'COIN_MAGNET') s.coinMagnetSec = 10;
          else if (p.t === 'TURBO_SURGE') s.turboSec = 6;
          else if (p.t === 'FOOD_MAGNET') s.foodMagnetSec = 9;
          else if (p.t === 'INVISIBILITY') s.invisibilitySec = 7;
          this.powerUps.splice(i, 1);
          break;
        }
      }
    }
    if (this.powerUps.length < 6) this.seedPowerUps(1);

    // 4. Broadcast authoritative world state to real clients
    const snakesPayload = [...this.snakes.values()].map(s => ({
      id: s.id, name: s.name, skinId: s.skinId, alive: s.alive,
      hx: Math.round(s.hx * 10) / 10, hy: Math.round(s.hy * 10) / 10,
      angle: Math.round(s.angle * 100) / 100,
      score: Math.floor(s.score), length: Math.floor(s.length),
      boosting: s.boosting,
      shieldSec: Math.round(s.shieldSec * 10) / 10,
      coinMagnetSec: Math.round(s.coinMagnetSec * 10) / 10,
      turboSec: Math.round(s.turboSec * 10) / 10,
      foodMagnetSec: Math.round(s.foodMagnetSec * 10) / 10,
      foodMagnetCooldownSec: Math.round(s.foodMagnetCooldownSec * 10) / 10,
      invisibilitySec: Math.round(s.invisibilitySec * 10) / 10,
      segX: s.segX.map(v => Math.round(v)),
      segY: s.segY.map(v => Math.round(v))
    }));

    const snapshot = {
      type: 'state',
      roomCode: this.code,
      timeSec: Math.round(this.timeSec * 100) / 100,
      snakes: snakesPayload,
      food: this.food.slice(0, 220),
      coins: this.coins,
      powerUps: this.powerUps,
      foodMagnetRadius: FOOD_MAGNET_RADIUS
    };

    for (const c of this.clients.values()) {
      c.sendJson({ ...snapshot, yourId: c.id });
    }
  }

  _killSnake(s, killer) {
    s.alive = false;
    s.boosting = false;
    if (killer) {
      killer.kills += 1;
      killer.coinsEarned += 25;
      killer.score += 50;
    }
    for (let i = 0; i < s.segX.length; i += 3) {
      this.food.push({
        x: s.segX[i], y: s.segY[i], r: 9.5, v: 4,
        c: FOOD_COLORS[i % FOOD_COLORS.length], d: true
      });
    }
    const client = this.clients.get(s.id);
    if (client) {
      const rank = 1 + [...this.snakes.values()].filter(o => o.alive && o.score > s.score).length;
      if (client.profile) {
        client.profile.coins += s.coinsEarned;
        storeDirty = true;
      }
      const matchId = `${this.code}-${s.id}-${Date.now()}`;
      recordServerScore(s.name, s.score, s.maxLength, s.kills, s.skinId, client.token, matchId, rank === 1);
      client.sendJson({
        type: 'game_over',
        finalScore: Math.floor(s.score),
        maxLength: s.maxLength,
        finalRank: rank,
        coinsEarned: s.coinsEarned,
        kills: s.kills,
        totalCoins: client.profile ? client.profile.coins : 0
      });
    }
  }
}

const rooms = new Map();

function getOrCreatePublicRoom() {
  for (const r of rooms.values()) {
    if (r.isPublic && r.clients.size < 25) return r;
  }
  const code = 'PUB-' + crypto.randomBytes(2).toString('hex').toUpperCase();
  const room = new GameRoom(code, true);
  rooms.set(code, room);
  return room;
}

function createPrivateRoom() {
  const code = crypto.randomBytes(3).toString('hex').toUpperCase();
  const room = new GameRoom(code, false);
  rooms.set(code, room);
  return room;
}

// Cleanup empty rooms and step populated rooms at 20 Hz
setInterval(() => {
  for (const [code, room] of rooms.entries()) {
    if (room.clients.size === 0) {
      rooms.delete(code);
    } else {
      room.step();
    }
  }
}, 1000 / TICK_HZ);

// --- HTTP Server + REST Endpoints ---
function readBodyJson(req, cb) {
  let raw = '';
  req.on('data', chunk => {
    raw += chunk;
    if (raw.length > 8192) req.destroy();
  });
  req.on('end', () => {
    try { cb(JSON.parse(raw || '{}')); } catch (_) { cb(null); }
  });
}

function sendJson(res, status, obj) {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store'
  });
  res.end(JSON.stringify(obj));
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url || '/', `http://localhost:${PORT}`);
  if (req.method === 'GET' && url.pathname === '/health') {
    let onlinePlayers = 0;
    for (const r of rooms.values()) onlinePlayers += r.clients.size;
    return sendJson(res, 200, { status: 'ok', rooms: rooms.size, onlinePlayers, serverDate: utcDayKey() });
  }
  if (req.method === 'GET' && url.pathname === '/api/shop-config') {
    return sendJson(res, 200, {
      billingEnabled: Boolean(process.env.MYKET_ACCESS_TOKEN),
      packages: COIN_PACKAGES,
      serverDate: utcDayKey()
    });
  }
  if (req.method === 'GET' && url.pathname === '/api/leaderboard') {
    const rawPeriod = url.searchParams.get('period');
    const period = rawPeriod === 'weekly' ? 'weekly' : (rawPeriod === 'totals' ? 'totals' : 'all');
    if (period === 'totals') {
      const totalsList = Object.values(store.playerTotals || {})
        .sort((a, b) => b.totalScore - a.totalScore)
        .slice(0, 100)
        .map((e, i) => ({
          rank: i + 1,
          nickname: e.nickname,
          score: e.totalScore,
          totalMatches: e.totalMatches,
          totalVictories: e.totalVictories,
          bestScore: e.bestScore,
          maxLength: e.bestLength,
          kills: e.totalKills,
          skinId: e.skinId
        }));
      return sendJson(res, 200, { period: 'totals', week: weekKey(), entries: totalsList });
    }
    const list = period === 'weekly' ? (store.weeklyScores[weekKey()] || []) : store.globalScores;
    return sendJson(res, 200, {
      period,
      week: weekKey(),
      entries: list.slice(0, 100).map((e, i) => ({
        rank: i + 1,
        nickname: e.nickname,
        score: e.score,
        maxLength: e.maxLength,
        kills: e.kills,
        skinId: e.skinId
      }))
    });
  }
  if (req.method === 'POST' && url.pathname === '/api/score') {
    return readBodyJson(req, (body) => {
      if (!body || typeof body.token !== 'string' || typeof body.matchId !== 'string') {
        return sendJson(res, 400, { ok: false, error: 'invalid_request' });
      }
      const profile = store.profiles[body.token];
      if (!profile) return sendJson(res, 401, { ok: false, error: 'unknown_session' });
      const score = Number(body.score);
      const maxLength = Number(body.maxLength);
      const kills = Number(body.kills || 0);
      if (!Number.isFinite(score) || score <= 0 || score > 5000000 || !Number.isFinite(maxLength) || maxLength < MIN_SEGMENTS || maxLength > 5000) {
        return sendJson(res, 400, { ok: false, error: 'invalid_score_bounds' });
      }
      const resRec = recordServerScore(
        profile.nickname,
        score,
        maxLength,
        Number.isFinite(kills) ? Math.min(kills, 500) : 0,
        body.skinId,
        body.token,
        body.matchId,
        Number(body.rank) === 1
      );
      if (!resRec.accepted) {
        return sendJson(res, resRec.reason === 'duplicate_match' ? 409 : 400, { ok: false, error: resRec.reason });
      }
      return sendJson(res, 200, { ok: true });
    });
  }
  if (req.method === 'POST' && url.pathname === '/api/daily-reward') {
    return readBodyJson(req, (body) => {
      if (!body || typeof body.token !== 'string') {
        return sendJson(res, 400, { error: 'invalid_request' });
      }
      const profile = store.profiles[body.token];
      if (!profile) return sendJson(res, 401, { error: 'unknown_session' });
      const today = utcDayKey();
      if (profile.dailyRewardDay === today) {
        return sendJson(res, 409, { error: 'already_claimed', serverDate: today });
      }
      const nextStreak = ((profile.dailyStreak || 0) % 7) + 1;
      const rewardCoins = DAILY_REWARDS[nextStreak - 1] || 100;
      profile.dailyRewardDay = today;
      profile.dailyStreak = nextStreak;
      profile.coins += rewardCoins;
      if (nextStreak === 7 && !profile.unlockedSkins.includes('tiger_orange')) {
        profile.unlockedSkins.push('tiger_orange');
      }
      storeDirty = true;
      return sendJson(res, 200, {
        ok: true,
        day: nextStreak,
        rewardCoins,
        coins: profile.coins,
        unlockedSkins: profile.unlockedSkins,
        serverDate: today
      });
    });
  }
  if (req.method === 'POST' && url.pathname === '/api/verify-purchase') {
    return readBodyJson(req, (body) => {
      if (!process.env.MYKET_ACCESS_TOKEN) {
        return sendJson(res, 501, {
          verified: false,
          error: 'billing_not_configured',
          message: 'MYKET_ACCESS_TOKEN is not configured on this server.'
        });
      }
      if (!body || typeof body.token !== 'string' || typeof body.productId !== 'string' || typeof body.orderId !== 'string' || typeof body.purchaseToken !== 'string') {
        return sendJson(res, 400, { verified: false, error: 'invalid_request' });
      }
      const profile = store.profiles[body.token];
      if (!profile) return sendJson(res, 401, { verified: false, error: 'unknown_session' });
      const pkg = COIN_PACKAGES.find(p => p.productId === body.productId);
      if (!pkg) return sendJson(res, 400, { verified: false, error: 'unknown_product' });
      if (!Array.isArray(profile.verifiedOrderIds)) profile.verifiedOrderIds = [];
      if (profile.verifiedOrderIds.includes(body.orderId)) {
        return sendJson(res, 409, { verified: false, error: 'duplicate_order' });
      }
      // Production deployment: call Myket Developer API using process.env.MYKET_ACCESS_TOKEN
      // to verify (packageName, productId, purchaseToken) before crediting coins.
      return sendJson(res, 501, {
        verified: false,
        error: 'verification_hook_required',
        message: 'Connect live Myket verification API call before enabling paid credits.'
      });
    });
  }
  if (req.method === 'POST' && url.pathname === '/api/purchase') {
    return readBodyJson(req, (body) => {
      if (!body || typeof body.token !== 'string' || typeof body.skinId !== 'string') {
        return sendJson(res, 400, { error: 'invalid_request' });
      }
      const profile = store.profiles[body.token];
      if (!profile) return sendJson(res, 401, { error: 'unknown_session' });
      if (!Object.prototype.hasOwnProperty.call(SKIN_PRICES, body.skinId)) {
        return sendJson(res, 400, { error: 'unknown_skin' });
      }
      if (profile.unlockedSkins.includes(body.skinId)) {
        return sendJson(res, 200, { ok: true, alreadyOwned: true, coins: profile.coins, unlockedSkins: profile.unlockedSkins });
      }
      const price = SKIN_PRICES[body.skinId];
      if (profile.coins < price) {
        return sendJson(res, 409, { error: 'insufficient_coins', coins: profile.coins });
      }
      profile.coins -= price;
      profile.unlockedSkins.push(body.skinId);
      storeDirty = true;
      return sendJson(res, 200, { ok: true, coins: profile.coins, unlockedSkins: profile.unlockedSkins });
    });
  }
  return sendJson(res, 404, { error: 'not_found' });
});

server.on('upgrade', (req, socket) => {
  const key = req.headers['sec-websocket-key'];
  if (!key || typeof key !== 'string') {
    socket.destroy();
    return;
  }
  const accept = crypto.createHash('sha1').update(key + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').digest('base64');
  socket.write(
    'HTTP/1.1 101 Switching Protocols\r\n' +
    'Upgrade: websocket\r\n' +
    'Connection: Upgrade\r\n' +
    `Sec-WebSocket-Accept: ${accept}\r\n\r\n`
  );

  const client = new WsClient(socket);
  client.onMessage = (msg) => {
    if (!msg || typeof msg.type !== 'string') return;
    if (msg.type === 'hello') {
      const { token, profile } = getOrCreateProfile(msg.token, msg.nickname);
      client.token = token;
      client.profile = profile;
      client.nickname = profile.nickname;
      client.skinId = Object.prototype.hasOwnProperty.call(SKIN_PRICES, msg.skinId) ? msg.skinId : 'persian_emerald';
      client.sendJson({
        type: 'welcome',
        sessionToken: token,
        serverDate: utcDayKey(),
        coins: profile.coins,
        unlockedSkins: profile.unlockedSkins
      });
    } else if (msg.type === 'quick_match') {
      const room = getOrCreatePublicRoom();
      room.addPlayer(client);
    } else if (msg.type === 'create_room') {
      const room = createPrivateRoom();
      room.addPlayer(client);
    } else if (msg.type === 'join_room' && typeof msg.code === 'string') {
      const code = msg.code.trim().toUpperCase();
      const room = rooms.get(code);
      if (!room) {
        client.sendJson({ type: 'error', code: 'room_not_found' });
        return;
      }
      room.addPlayer(client);
    } else if (msg.type === 'input' && client.room) {
      const now = Date.now();
      if (now - client.lastInputMs < 20) return; // basic rate limit
      client.lastInputMs = now;
      const s = client.room.snakes.get(client.id);
      if (s && s.alive) {
        if (typeof msg.angle === 'number' && Number.isFinite(msg.angle)) {
          s.targetAngle = normalizeAngle(msg.angle);
        }
        s.boosting = Boolean(msg.boosting);
      }
    } else if (msg.type === 'activate_food_magnet' && client.room) {
      const s = client.room.snakes.get(client.id);
      if (s && s.alive && s.foodMagnetCooldownSec <= 0 && s.foodMagnetSec <= 0) {
        s.foodMagnetSec = FOOD_MAGNET_DURATION_SEC;
        s.foodMagnetCooldownSec = FOOD_MAGNET_COOLDOWN_SEC;
        client.sendJson({
          type: 'food_magnet_activated',
          durationSec: FOOD_MAGNET_DURATION_SEC,
          cooldownSec: FOOD_MAGNET_COOLDOWN_SEC,
          radius: FOOD_MAGNET_RADIUS
        });
      }
    } else if (msg.type === 'ping') {
      client.sendJson({ type: 'pong', ts: Number(msg.ts) || Date.now() });
    }
  };
  client.onClose = () => {
    if (client.room) client.room.removePlayer(client);
  };
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`MARSTAN authoritative WebSocket server listening on port ${PORT}`);
});
