const fs = require('node:fs')
const path = require('node:path')
const { parse } = require('@vue/compiler-dom')
const root = path.resolve(__dirname, '..')
const native = new Set(['view', 'text', 'image', 'scroll-view', 'swiper', 'swiper-item', 'input', 'button', 'radio-group', 'radio', 'checkbox-group', 'checkbox', 'navigator', 'form', 'label', 'video', 'canvas', 'template'])
function slotOf(node) { return node.props?.find(prop => prop.type === 6 && prop.name === 'slot' && prop.value) }
function transform(source) {
  const ast = parse(source)
  function render(node, removeSlot = false) {
    const start = node.loc.start.offset
    let result = source.slice(start, node.loc.end.offset)
    const edits = []
    if (removeSlot) {
      const attr = slotOf(node)
      if (attr) edits.push([attr.loc.start.offset - start, attr.loc.end.offset - start, ''])
    }
    const groups = new Map()
    if (!native.has(node.tag)) {
      for (const child of node.children || []) {
        const attr = slotOf(child)
        if (attr) {
          const name = attr.value.content
          groups.set(name, [...(groups.get(name) || []), child])
        }
      }
    }
    for (const child of node.children || []) {
      const attr = slotOf(child)
      const group = attr && groups.get(attr.value.content)
      const replacement = group
        ? (group[0] === child ? `<template #${attr.value.content}>${group.map(item => render(item, true)).join('\n')}</template>` : '')
        : render(child, !!attr && native.has(node.tag))
      edits.push([child.loc.start.offset - start, child.loc.end.offset - start, replacement])
    }
    for (const [a, b, replacement] of edits.sort((a, b) => b[0] - a[0])) result = result.slice(0, a) + replacement + result.slice(b)
    return result
  }
  return render(ast)
}
let count = 0
for (const folder of ['components', 'pages', 'pagesOnw', 'uview-ui', 'uni_modules']) {
  function walk(dir) {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const file = path.join(dir, entry.name)
      if (entry.isDirectory()) walk(file)
      else if (file.endsWith('.vue')) {
        const source = fs.readFileSync(file, 'utf8')
        const start = source.indexOf('<template>')
        const script = source.indexOf('<script')
        if (start < 0 || script < 0 || !/\bslot=/.test(source.slice(start, script))) continue
        const end = source.lastIndexOf('</template>', script)
        if (end < 0) continue
        const content = source.slice(start + 10, end)
        const converted = transform(content)
        if (content !== converted) {
          fs.writeFileSync(file, source.slice(0, start + 10) + converted + source.slice(end))
          count++
        }
      }
    }
  }
  walk(path.join(root, folder))
}
console.log(`adapted named-slot files: ${count}`)
