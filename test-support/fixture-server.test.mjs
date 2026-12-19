import test from 'node:test';
import assert from 'node:assert/strict';
import { once } from 'node:events';
import { createFixtureServer } from './fixture-server.mjs';

test('fixtures serve feeds, a site with two feeds, and failure scenarios', async t => {
  const server = createFixtureServer().listen(0, '127.0.0.1');
  await once(server, 'listening');
  t.after(() => { server.closeAllConnections(); server.close(); });
  const base = `http://127.0.0.1:${server.address().port}`;
  const text = async path => (await fetch(base + path)).text();
  const scenario = name => fetch(`${base}/__scenario?name=${name}`, { method: 'POST' });

  assert.match(await text('/feeds/low-tech-notes.xml'), /Why plain text keeps outliving every app/);
  // Signal Weekly is link-only: a <comments> element, and a description that is just that link.
  const discussion = 'https://signalweekly.example/item?id=4242';
  const linkOnly = await text('/feeds/signal-weekly.xml');
  assert.ok(linkOnly.includes(`<comments>${discussion}</comments>`));
  assert.ok(linkOnly.includes(`<description>&lt;a href=&quot;${discussion}&quot;&gt;Comments&lt;/a&gt;</description>`));
  assert.equal((await text('/lowtechnotes')).match(/rel="alternate"/g).length, 2);
  assert.equal((await text('/feeds.opml')).match(/xmlUrl/g).length, 7);
  assert.equal((await fetch(`${base}/feeds/none.xml`)).status, 404);
  // An article whose own page has more than its feed, a feed listed off loopback, and a library of many feeds.
  assert.ok((await text('/feeds/field-guide.xml')).includes('<link>http://127.0.0.1:3210/articles/personal-website</link>'));
  assert.match(await text('/articles/personal-website'), /A page that stays put/);
  const picture = Buffer.from(await (await fetch(`${base}/images/homepage.png`)).arrayBuffer());
  assert.deepEqual([...picture.subarray(0, 8)], [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  assert.ok((await text('/plain.opml')).includes(`xmlUrl="http://10.0.2.2:${server.address().port}/feeds/low-tech-links.xml"`));
  const bulk = await text('/bulk.opml?feeds=120');
  assert.equal(bulk.match(/xmlUrl/g).length, 120);
  assert.ok(bulk.includes('/bulk/1.xml') && !bulk.includes('/bulk/0.xml'));
  await scenario('updated');
  assert.match(await text('/feeds/low-tech-notes.xml'), /A new post just arrived/);
  await scenario('broken');
  assert.doesNotMatch(await text('/feeds/kernel-diary.xml'), /<rss/);
  await scenario('offline');
  await assert.rejects(fetch(`${base}/feeds/the-margin.xml`));
  assert.equal((await (await fetch(`${base}/health`)).json()).scenario, 'offline');
  assert.equal((await scenario('nonsense')).status, 400);
});
