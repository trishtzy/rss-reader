import http from 'node:http';
import zlib from 'node:zlib';

// Synthetic feeds matching the design's sample content. Never proxies to a live site.
// The device reaches the server at this address through `adb reverse`, whatever port it listens on.
export const BASE = 'http://127.0.0.1:3210';
export const SCENARIOS = ['normal', 'offline', 'updated', 'broken'];

const MINUTE = 60_000, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
const post = (slug, title, age, excerpt, extra = {}) => ({ slug, title, age, excerpt, ...extra });

const plainText = `<p>Every few years I move my notes into a new app. Each one promises that this time my thinking will finally be organised. Each one is gone, or changed beyond recognition, a few years later.</p>
<p>The files that survived every move were the boring ones: a folder of plain text, named by date. They open in any editor, on any machine, and they will still open long after the apps I used to write them have shut down.</p>
<p>Plain text asks for very little. No account, no sync service, no export button. It is the one format I trust to still be readable when I am not around to convert it.</p>
<p>That does not mean apps are bad. It means the app should sit on top of the text, not hold it hostage.</p>`;

const jobQueue = `<p>The old runner lost jobs whenever a worker died <em>between</em> reading and acknowledging. The new one is <strong>one table</strong> and one lock.</p>
<h2>The table</h2><pre><code>CREATE TABLE jobs (
  id bigserial PRIMARY KEY,
  payload jsonb NOT NULL
);</code></pre>
<p>Workers claim rows with <code>FOR UPDATE SKIP LOCKED</code>, described in the <a href="/manual">manual</a>.</p>
<blockquote><p>Boring technology is a feature.</p></blockquote>
<ul><li>No broker to run</li><li>No message lost</li></ul><ol><li>Claim</li><li>Work</li><li>Delete</li></ol>
<p><img src="${BASE}/images/queue.png" alt="Diagram of the queue"></p>
${'<p>Each step runs in a single transaction, so a crash simply releases the row for the next worker to pick up again.</p>'.repeat(12)}`;

const DISCUSSION = 'https://signalweekly.example/item?id=4242';

export const feeds = {
  'low-tech-notes': { title: 'Low Tech Notes', site: 'https://lowtechnotes.blog', folder: 'Tech', author: 'Mara Ellis', posts: [
    post('plain-text', 'Why plain text keeps outliving every app', 12 * MINUTE, 'Notes I wrote years ago still open everywhere. Most of the clever editors I moved to since then do not.', { body: plainText }),
    post('paper', 'A week with a paper calendar', 3 * DAY, 'It never once asked me to update it.'),
    post('rss', 'RSS never left', 5 * DAY, 'The feed reader is still the calmest way to follow the web.'),
  ] },
  'the-margin': { title: 'The Margin', site: 'https://themargin.design', folder: 'Design', author: 'Noor Haddad', posts: [
    post('second-read', 'Designing for the second read', 48 * MINUTE, 'Most people skim a page once. The ones who come back are looking for something different, and the layout should help them find it.'),
    post('grids', 'Grids are a promise, not a cage', 26 * HOUR, 'A layout grid tells the reader where things will be. Breaking it should be rare and on purpose.'),
  ] },
  'kernel-diary': { title: 'Kernel Diary', site: 'https://kerneldiary.dev', folder: 'Tech', author: 'Ivo Lindqvist', posts: [
    post('job-queue', 'A small job queue that never drops a message', 2 * HOUR, 'Rebuilding a background runner around one Postgres table and a single advisory lock.', { body: jobQueue }),
  ] },
  'field-guide': { title: 'Field Guide', site: 'https://fieldguide.example', folder: 'Culture', author: 'Sana Okafor', posts: [
    // The feed sends only a summary. The article's own page, served here, has the whole text and a picture.
    post('personal-website', 'The quiet return of the personal website', 3 * HOUR, 'Hand-made homepages are back, and this time their owners mean to keep them.', { link: `${BASE}/articles/personal-website` }),
  ] },
  'signal-weekly': { title: 'Signal Weekly', site: 'https://signalweekly.example', folder: 'Culture', author: '', posts: [
    // Link-only, like Hacker News: the description is nothing but a link to the discussion.
    post('slow-software', 'Slow software, fast trains', 5 * HOUR, `<a href="${DISCUSSION}">Comments</a>`, { comments: DISCUSSION }),
  ] },
  'query-plan': { title: 'Query Plan', site: 'https://queryplan.example', folder: 'Tech', author: '', posts: [] },
  'type-notes': { title: 'Type Notes', site: 'https://typenotes.example', folder: 'Design', author: 'Jun Park', posts: [
    post('italics', 'When italics whisper', 9 * DAY, 'Emphasis works best when the rest of the page stays calm.'),
  ] },
  'low-tech-links': { title: 'Low Tech Notes — Links', site: 'https://lowtechnotes.blog', folder: 'Tech', author: 'Mara Ellis', hidden: true, posts: [
    post('link-1', 'A text editor in 500 lines', 2 * DAY, 'Short and readable.'),
    post('link-2', 'The case for small files', 9 * DAY, 'Worth your time.'),
  ] },
};

const escape = text => text.replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);

function rss(feed, scenario, now) {
  const posts = scenario === 'updated' && feed.title === 'Low Tech Notes'
    ? [post('breaking', 'A new post just arrived', MINUTE, 'Published while you were reading.'), ...feed.posts] : feed.posts;
  return `<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/" xmlns:dc="http://purl.org/dc/elements/1.1/"><channel>
<title>${escape(feed.title)}</title><link>${feed.site}</link>
${posts.map(p => `<item><title>${escape(p.title)}</title><link>${p.link ?? `${feed.site}/${p.slug}`}</link><guid isPermaLink="false">${p.slug}</guid>
<dc:creator>${escape(feed.author)}</dc:creator><pubDate>${new Date(now - p.age).toUTCString()}</pubDate>${p.comments ? `<comments>${escape(p.comments)}</comments>` : ''}
<description>${escape(p.excerpt)}</description>${p.body ? `<content:encoded><![CDATA[${p.body}]]></content:encoded>` : ''}</item>`).join('\n')}
</channel></rss>`;
}

// Many plain feeds, for measuring a large library. Every 25th answers slowly and every 100th never answers.
export const BULK_SLOW = 25, BULK_SILENT = 100, BULK_ITEMS = 20;
function bulk(number, now) {
  const items = Array.from({ length: BULK_ITEMS }, (_, i) => `<item><title>Bulk ${number} post ${i}</title><link>https://bulk${number}.example/${i}</link>
<guid isPermaLink="false">bulk-${number}-${i}</guid><pubDate>${new Date(now - (i * 1000 + number) * MINUTE).toUTCString()}</pubDate>
<description>Post ${i} of feed ${number}, with a sentence or two of text so that it weighs what a summary usually weighs.</description></item>`);
  return `<?xml version="1.0" encoding="UTF-8"?><rss version="2.0"><channel><title>Bulk ${number}</title><link>https://bulk${number}.example</link>
${items.join('\n')}</channel></rss>`;
}

export function opml() {
  const visible = Object.entries(feeds).filter(([, feed]) => !feed.hidden);
  const folders = [...new Set(visible.map(([, feed]) => feed.folder))];
  return `<?xml version="1.0"?><opml version="2.0"><head><title>Fixture</title></head><body>
${folders.map(folder => `<outline text="${folder}">${visible.filter(([, f]) => f.folder === folder)
    .map(([slug, f]) => `<outline type="rss" text="${f.title}" xmlUrl="${BASE}/feeds/${slug}.xml" htmlUrl="${f.site}"/>`).join('')}</outline>`).join('\n')}
</body></opml>`;
}

/** What a feed reached without loopback lists, for the journeys about sites without HTTPS. An emulator reaches the host at 10.0.2.2. */
export const plainOpml = port => `<?xml version="1.0"?><opml version="2.0"><head><title>Plain</title></head><body>
<outline text="Tech"><outline type="rss" text="Low Tech Notes — Links" xmlUrl="http://10.0.2.2:${port}/feeds/low-tech-links.xml"/></outline>
</body></opml>`;

/** The first [count] bulk feeds. Numbering starts at 1 because every 100th never answers. */
export const bulkOpml = count => `<?xml version="1.0"?><opml version="2.0"><head><title>Bulk</title></head><body>
<outline text="Bulk">${Array.from({ length: count }, (_, i) => `<outline type="rss" text="Bulk ${i + 1}" xmlUrl="${BASE}/bulk/${i + 1}.xml"/>`).join('')}</outline>
</body></opml>`;

const ARTICLE = `<!doctype html><html><head><title>The quiet return of the personal website</title></head><body>
<nav><a href="/">Field Guide</a> <a href="/about">About</a></nav>
<article><h1>The quiet return of the personal website</h1>
<p>Hand-made homepages are back, and this time their owners mean to keep them.</p>
<p><img src="/images/homepage.png" alt="A hand-drawn homepage" width="320" height="180"></p>
<p>For a decade the advice was to write where the readers already were. The platforms were free, the audience was built in, and a site of your own looked like a hobby for people with too much time.</p>
<p>Then the platforms changed their minds, one after another, about what they wanted to show and to whom. Writers who had spent years there found that they owned nothing but an export file.</p>
<h2>A page that stays put</h2>
<p>A personal website is small and stubborn. It has an address that does not change when a company is sold, and a feed that anyone can follow without asking permission.</p>
<p>The new homepages are plainer than the old ones. Most are a list of posts, a short page about the author and a feed. That is all a reader needs.</p>
<p>Nobody expects them to replace the platforms. They only have to outlast them.</p></article>
<footer>Field Guide, written by Sana Okafor</footer></body></html>`;

/** A plain orange picture, big enough to see in an article. */
function picture(width, height) {
  const chunk = (type, data) => {
    const body = Buffer.concat([Buffer.from(type), data]), out = Buffer.alloc(body.length + 8);
    out.writeUInt32BE(data.length, 0); body.copy(out, 4); out.writeUInt32BE(zlib.crc32(body), body.length + 4);
    return out;
  };
  const header = Buffer.alloc(13);
  header.writeUInt32BE(width, 0); header.writeUInt32BE(height, 4); header.set([8, 2, 0, 0, 0], 8);
  const row = Buffer.concat([Buffer.from([0]), Buffer.alloc(width * 3, Buffer.from([0xd9, 0x5f, 0x2b]))]);
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]), chunk('IHDR', header),
    chunk('IDAT', zlib.deflateSync(Buffer.concat(Array(height).fill(row)))), chunk('IEND', Buffer.alloc(0)),
  ]);
}
const HOMEPAGE = picture(320, 180);

const PIXEL = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPj/HwADBwIAMCbHYQAAAABJRU5ErkJggg==', 'base64');

export function createFixtureServer() {
  let scenario = 'normal';
  return http.createServer((request, response) => {
    const url = new URL(request.url, BASE);
    const send = (body, type = 'application/json', status = 200) => {
      response.writeHead(status, { 'Content-Type': type, 'Cache-Control': 'no-store' });
      response.end(body);
    };
    const json = (body, status) => send(JSON.stringify(body), 'application/json', status);
    if (url.pathname === '/__scenario' && request.method === 'POST') {
      const next = url.searchParams.get('name');
      if (!SCENARIOS.includes(next)) return json({ error: 'Unknown scenario' }, 400);
      scenario = next;
      return json({ scenario });
    }
    if (url.pathname === '/health') return json({ ready: true, scenario });
    // As with no connection, nothing answers. Only the two addresses above, which the tests steer by, still do.
    if (scenario === 'offline') return request.socket.destroy();
    if (url.pathname === '/feeds.opml') return send(opml(), 'text/x-opml');
    if (url.pathname === '/images/queue.png') return send(PIXEL, 'image/png');
    if (url.pathname === '/images/homepage.png') return send(HOMEPAGE, 'image/png');
    if (url.pathname === '/articles/personal-website') return send(ARTICLE, 'text/html; charset=utf-8');
    if (url.pathname === '/plain.opml') return send(plainOpml(request.socket.localPort), 'text/x-opml');
    if (url.pathname === '/bulk.opml') return send(bulkOpml(Math.min(Number(url.searchParams.get('feeds')) || 30, 2000)), 'text/x-opml');
    // A site advertising two feeds, as in the Add a feed design.
    if (url.pathname === '/lowtechnotes') return send(`<!doctype html><title>Low Tech Notes</title>
<link rel="alternate" type="application/rss+xml" href="/feeds/low-tech-notes.xml"><link rel="alternate" type="application/rss+xml" href="/feeds/low-tech-links.xml">`, 'text/html');
    const number = Number(url.pathname.match(/^\/bulk\/(\d+)\.xml$/)?.[1] ?? NaN);
    if (!Number.isNaN(number)) {
      if (number % BULK_SILENT === 0) return;
      const answer = () => send(bulk(number, Date.now()), 'application/rss+xml; charset=utf-8');
      return number % BULK_SLOW === 0 ? setTimeout(answer, 2000) : answer();
    }
    const feed = feeds[url.pathname.match(/^\/feeds\/([\w-]+)\.xml$/)?.[1]];
    if (feed) {
      if (scenario === 'broken' && feed.title === 'Kernel Diary') return send('<html>Not a feed</html>', 'text/html');
      return send(rss(feed, scenario, Date.now()), 'application/rss+xml; charset=utf-8');
    }
    send('<!doctype html><title>Nothing here</title>', 'text/html', url.pathname === '/nofeed' ? 200 : 404);
  });
}

if (process.argv[1] && import.meta.url === new URL(process.argv[1], 'file:').href) {
  const port = Number(process.env.FIXTURE_PORT || 3210);
  const server = createFixtureServer();
  server.listen(port, '127.0.0.1', () => process.stdout.write(`RSS fixtures listening on http://127.0.0.1:${port}\n`));
  for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => { server.closeAllConnections(); server.close(); });
}
