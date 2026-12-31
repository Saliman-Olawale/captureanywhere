// Checks the result of "ng build scan" (TC-15-01, TC-15-02). Run it after the build: npm run test:pwa
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

const BUILD = new URL('../../dist/scan/browser/', import.meta.url);
const read = (file) => readFileSync(new URL(file, BUILD));

test('TC-15-01 the manifest makes the app installable', () => {
  const manifest = JSON.parse(read('manifest.webmanifest'));

  assert.ok(manifest.name && manifest.short_name && manifest.start_url);
  assert.equal(manifest.display, 'standalone');
  for (const size of [192, 512]) {
    const icon = manifest.icons.find(({ sizes }) => sizes === `${size}x${size}`);
    assert.equal(read(icon.src).readUInt32BE(16), size, 'real width of the PNG file');
  }
});

test('TC-15-02 the service worker keeps the whole app shell', () => {
  assert.ok(read('ngsw-worker.js').length > 0);
  const { assetGroups } = JSON.parse(read('ngsw.json'));
  const shell = assetGroups.find(({ installMode }) => installMode === 'prefetch').urls;

  const files = [
    ...read('index.html')
      .toString()
      .matchAll(/(?:src|href)="([^"/]+\.(?:js|css))"/g),
  ];
  assert.ok(files.length > 0);
  for (const file of ['index.html', ...files.map(([, name]) => name)]) {
    assert.ok(shell.includes(`/${file}`), `${file} is not kept`);
  }
});
