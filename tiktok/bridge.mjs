// Reads your TikTok LIVE chat and passes it to the mod on this computer.
// Uses the unofficial tiktok-live-connector library.
import { pathToFileURL } from 'node:url';

const MOD = 'http://127.0.0.1:25585';
const post = (path, body = '') => fetch(MOD + path, { method: 'POST', body });

export function toLine(data) {
  const u = data?.user ?? {};
  const name = u.uniqueId || u.displayId || u.nickname;
  const text = data?.comment ?? data?.content;
  return name && text ? `${String(name).replace(/\n/g, ' ')}\n${text}` : null;
}

async function main() {
  const test = process.argv.includes('--test');
  const { TikTokLiveConnection, WebcastEvent } = test ? {} : await import('tiktok-live-connector');
  let current = '', connection = null, retryAt = 0, n = 0;
  console.log('Bridge running. Keep this window open.');

  for (;;) {
    try {
      const wanted = (await (await post('/config')).text()).trim().replace(/^@/, '');
      if (test) {
        await post('/status', 'TEST MODE: fake viewers');
        await post('/chat', `test_viewer${(n++ % 20) + 1}\n!join`);
      } else if (wanted !== current || (wanted && !connection && Date.now() > retryAt)) {
        connection?.disconnect();
        connection = null;
        current = wanted;
        if (!wanted) await post('/status', 'Type your TikTok username in the menu');
        else {
          await post('/status', `Connecting to @${wanted}...`);
          const c = new TikTokLiveConnection(wanted, { processInitialData: false });
          c.on(WebcastEvent.CHAT, (d) => { const l = toLine(d); if (l) post('/chat', l).catch(() => {}); });
          c.on('disconnected', () => { if (connection === c) { connection = null; retryAt = Date.now() + 10000; } });
          c.on('error', (e) => console.error(e?.info ?? e?.message ?? e));
          try {
            await c.connect();
            connection = c;
            await post('/status', `Connected to @${wanted}`);
          } catch (e) {
            console.error(e?.message ?? e);
            retryAt = Date.now() + 15000;
            await post('/status', `Cannot connect to @${wanted} (are you LIVE?)`);
          }
        }
      } else if (connection) await post('/status', `Connected to @${current}`);
    } catch {
      // Minecraft is not running yet.
    }
    await new Promise((r) => setTimeout(r, 2000));
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main();
