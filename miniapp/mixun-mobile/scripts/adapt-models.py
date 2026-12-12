"""原位适配 Vue2 组件双向绑定，保留组件 API 和业务页面。"""
from pathlib import Path
import re
root = Path(__file__).resolve().parents[1]
paths = list((root / 'uview-ui/components').rglob('*.vue')) + list((root / 'components').rglob('*.vue'))
changed = []
for path in paths:
    s = path.read_text(encoding='utf-8-sig')
    if 'props:' not in s and 'props :' not in s: continue
    start = s.find('<script')
    if start < 0: continue
    script = s[start:]
    if 'modelValue: { default: undefined }' in script: continue
    props = re.search(r'props\s*:\s*\{', script)
    if not props: continue
    # 仅处理确有 value prop 的组件，避免改写业务对象字段。
    tail = script[props.end():]
    depth = 1; quote = None; escape = False; end = 0
    for index, char in enumerate(tail):
        if quote:
            if escape: escape = False
            elif char == '\\': escape = True
            elif char == quote: quote = None
        elif char in "'\"`": quote = char
        elif char == '{': depth += 1
        elif char == '}':
            depth -= 1
            if depth == 0: end = index; break
    if not re.search(r'(?m)^\s*value\s*:', tail[:end]): continue
    script = script[:props.end()] + '\n    modelValue: { default: undefined },' + script[props.end():]
    script = re.sub(r'this\.value\b', 'this.$legacyModelValue', script)
    script = re.sub(r'this\.\$emit\(\s*[\'\"]input[\'\"]\s*,?', 'this.$legacyEmit(', script)
    # value 监听改为同时覆盖旧 :value 与新 v-model 的归一化计算值。
    watch = re.search(r'watch\s*:\s*\{', script)
    if watch:
        before, watched = script[:watch.end()], script[watch.end():]
        watched = re.sub(r'(?m)^(\s*)value(\s*[:(])', r'\1$legacyModelValue\2', watched, count=1)
        script = before + watched
    template = s[:start]
    def expression(match):
        text = match.group()
        if '="' in text:
            name, value = text.split('="', 1)
            return name + '="' + re.sub(r'(?<![.\w])value\b', '$legacyModelValue', value)
        return re.sub(r'(?<![.\w])value\b', '$legacyModelValue', text)
    template = re.sub(r'(?:v-[\w:-]+|:[\w:-]+)="[^"]*"', expression, template)
    template = re.sub(r'\{\{[^}]*\}\}', expression, template)
    s = template + script
    path.write_text(s, encoding='utf-8')
    changed.append(path.relative_to(root).as_posix())
print('adapted model components:', len(changed))
print('\n'.join(changed))
