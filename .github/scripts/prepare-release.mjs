// Bumps the version in package/package.json and dates the `## Unreleased`
// section of package/CHANGELOG.md. Prints the new version.
//
//   node .github/scripts/prepare-release.mjs patch|minor|major
import { execFileSync } from 'node:child_process';
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const packageDir = fileURLToPath(new URL('../../package/', import.meta.url));
const changelogPath = `${packageDir}CHANGELOG.md`;
const heading = /^## Unreleased[ \t]*$/m;

function fail(message) {
  console.error(message);
  process.exit(1);
}

const bump = process.argv[2];
if (!['patch', 'minor', 'major'].includes(bump)) {
  fail('Usage: prepare-release.mjs patch|minor|major');
}

// Check the changelog first, so a failed run leaves no files changed.
const changelog = readFileSync(changelogPath, 'utf8');
const match = heading.exec(changelog);
if (!match) {
  fail('package/CHANGELOG.md has no "## Unreleased" section.');
}
const notes = changelog.slice(match.index + match[0].length).split(/^## /m)[0];
if (!notes.trim()) {
  fail('The "## Unreleased" section in package/CHANGELOG.md is empty.');
}

execFileSync('npm', ['version', bump, '--no-git-tag-version'], {
  cwd: packageDir,
  stdio: ['ignore', 'ignore', 'inherit'],
});
const { version } = JSON.parse(readFileSync(`${packageDir}package.json`, 'utf8'));
const date = new Date().toISOString().slice(0, 10);
writeFileSync(changelogPath, changelog.replace(heading, `## ${version} - ${date}`));

console.log(version);
