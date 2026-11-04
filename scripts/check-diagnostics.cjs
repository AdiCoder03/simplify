// Source coverage guard, not proof that every callback or OS failure is observable.
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
const roots = ['app', 'shared', 'savour', 'stride', 'grove'].map(name => path.join(root, name, 'src/main/java'));
function mask(source) {
  const result = source.split('');
  function blank(start, end) { for (let i = start; i < end; i++) if (result[i] !== '\n') result[i] = ' '; }
  for (let i = 0; i < source.length; i++) {
    let end;
    if (source.startsWith('//', i)) end = source.indexOf('\n', i + 2);
    else if (source.startsWith('/*', i)) { end = source.indexOf('*/', i + 2); if (end >= 0) end += 2; }
    else if (source.startsWith('"""', i)) { end = source.indexOf('"""', i + 3); if (end >= 0) end += 3; }
    else if (source[i] === '"' || source[i] === "'") {
      const quote = source[i]; end = i + 1;
      while (end < source.length) { if (source[end] === '\\') { end += 2; continue; } if (source[end++] === quote) break; }
    } else continue;
    if (end < 0) end = source.length;
    blank(i, end); i = end - 1;
  }
  return result.join('');
}
const sites = [];
function walk(folder) {
  for (const entry of fs.readdirSync(folder, { withFileTypes: true })) {
    const file = path.join(folder, entry.name);
    if (entry.isDirectory()) walk(file);
    else if (entry.name.endsWith('.java')) {
      const source = fs.readFileSync(file, 'utf8'), code = mask(source), relative = path.relative(root, file).replaceAll('\\', '/');
      if (!relative.includes('/diagnostics/') && !relative.includes('/agents/')) {
        for (const match of code.matchAll(/Executors\.new(?:SingleThread|FixedThreadPool|ScheduledThreadPool)/g)) {
          sites.push({ file: relative, line: source.slice(0, match.index).split('\n').length, status: 'MISSING', kind: 'unobserved-executor' });
        }
      }
      for (const match of code.matchAll(/catch\s*\(([^)]+)\)\s*\{/g)) {
        const start = match.index + match[0].length; let end = start, depth = 1;
        while (end < code.length && depth) { if (code[end] === '{') depth++; if (code[end] === '}') depth--; end++; }
        const body = code.slice(start, end), original = source.slice(start, end);
        const status = relative.includes('/diagnostics/') ? 'logger-self-protection'
          : /FailureLog\.(capture|signal)\s*\(|android\.util\.Log\.e\s*\(/.test(body) ? 'logged'
          : /diagnostics:expected/.test(original) ? 'expected-control-flow' : 'MISSING';
        sites.push({ file: relative, line: source.slice(0, match.index).split('\n').length, status });
      }
    }
  }
}
roots.forEach(walk);
const missing = sites.filter(site => site.status === 'MISSING');
const report = { scope: 'main-source catch sites; callbacks and non-exception results require separate tests', counts: {}, sites };
for (const site of sites) report.counts[site.status] = (report.counts[site.status] || 0) + 1;
if (process.argv.includes('--write')) fs.writeFileSync(path.join(root, 'docs/FAILURE-COVERAGE.json'), JSON.stringify(report, null, 2) + '\n');
if (missing.length) { process.stderr.write(JSON.stringify(missing, null, 2) + '\n'); process.exitCode = 1; }
else process.stdout.write('Diagnostic catch-site audit passed: ' + JSON.stringify(report.counts) + '\n');
