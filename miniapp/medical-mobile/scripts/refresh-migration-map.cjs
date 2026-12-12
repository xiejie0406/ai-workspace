const fs = require('node:fs')
const path = require('node:path')
const crypto = require('node:crypto')
const root = path.resolve(__dirname, '..')
const file = path.join(root, 'migration-source-map.json')
const manifest = JSON.parse(fs.readFileSync(file, 'utf8'))
for (const row of manifest.files) {
  const data = fs.readFileSync(path.join(root, row.target))
  row.targetSha256 = crypto.createHash('sha256').update(data).digest('hex')
  row.targetBytes = data.length
  row.status = row.targetSha256 === row.sourceSha256 ? 'preserved' : 'compatibility-adapted'
}
const excluded = new Set(['node_modules', 'dist', 'logs', 'unpackage', '.hbuilderx', '.git'])
const walk = directory => fs.readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
  if (entry.isDirectory() && excluded.has(entry.name)) return []
  const entryPath = path.join(directory, entry.name)
  return entry.isDirectory() ? walk(entryPath) : [path.relative(root, entryPath).replaceAll('\\', '/')]
})
const originals = new Set(manifest.files.map(row => row.target))
manifest.targetExcludedDirectories = Array.from(excluded)
manifest.newFiles = walk(root).filter(name => name !== 'migration-source-map.json' && !originals.has(name)).sort()
fs.writeFileSync(file, JSON.stringify(manifest, null, 2) + '\n')
console.log(JSON.stringify({ sourceFiles: manifest.files.length, preserved: manifest.files.filter(row => row.status === 'preserved').length, adapted: manifest.files.filter(row => row.status !== 'preserved').length, additionalSourceFiles: manifest.newFiles.length }))
