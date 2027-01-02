// Checks, before they go online, the files of "ng build scan" and "ng build console" (CA-86).
// Run it after the build: npm run test:online
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { test } from 'node:test';
import { gzipSync } from 'node:zlib';

const MAX_FIRST_LOAD = 300_000;

// The budgets of angular.json count uncompressed files: they cannot check this limit.
const firstLoad = (folder, page) =>
  [...page.matchAll(/(?:src|href)="([^"/]+\.(?:js|css))"/g)]
    .map(([, file]) => gzipSync(readFileSync(new URL(file, folder))).length)
    .reduce((total, size) => total + size, 0);

for (const app of ['scan', 'console']) {
  const folder = new URL(`../dist/${app}/browser/`, import.meta.url);
  const read = (file) => readFileSync(new URL(file, folder), 'utf8');

  test(`TC-86-04 ${app}: the security headers are published and strict`, () => {
    const headers = read('_headers');
    const scripts = headers.match(/script-src ([^;]+);/)[1];

    assert.equal(scripts, "'self'");
    assert.match(headers, app === 'scan' ? /camera=\(self\)/ : /camera=\(\)/);
  });

  test(`TC-86-05 ${app}: no script inside the page, the headers would block it`, () => {
    assert.doesNotMatch(read('index.html'), /<script(?![^>]*\ssrc=)|\son\w+=/);
  });

  test(`TC-86-08 ${app}: the first load stays below ${MAX_FIRST_LOAD / 1000} kB compressed`, () => {
    const size = firstLoad(folder, read('index.html'));

    assert.ok(size > 0);
    assert.ok(size <= MAX_FIRST_LOAD, `${size} bytes, ${size - MAX_FIRST_LOAD} too many`);
  });

  test(`TC-86-10 ${app}: no secret in the files`, () => {
    const secrets =
      /eyJ[\w-]{10,}\.|-----BEGIN|(?:api[_-]?key|secret|password)["']?\s*[:=]\s*["'][^"']{8,}/i;
    for (const file of readdirSync(folder).filter((name) => /\.(js|css|html|json)$/.test(name))) {
      assert.doesNotMatch(read(file), secrets, file);
    }
  });
}
