from pathlib import Path
import re
root = Path(__file__).resolve().parents[1]
api = 'http://127.0.0.1:8096/mixun/api/'
resource = 'http://127.0.0.1:8096/mixun/resources'
def expressions(text, template=False):
    def replace(match):
        url = match.group(2)
        if url.startswith(api): return 'runtime.apiBase + ' + repr(url[len(api):].lstrip('/'))
        return ('$resource' if template else 'localResource') + '(' + repr(url[len(resource):].lstrip('/')) + ')'
    return re.sub(r'([\'\"])(http://127\.0\.0\.1:8096/mixun/(?:api/|resources)[^\'\"\n]*)\1', replace, text)
for folder in ['api', 'common', 'components', 'pages', 'pagesOnw', 'utils']:
    for path in (root / folder).rglob('*'):
        if not path.is_file() or path.suffix not in {'.js', '.vue'} or path.name == 'runtime.js': continue
        original = path.read_text(encoding='utf-8-sig')
        if api not in original and resource not in original: continue
        if path.suffix == '.vue':
            start = original.index('<script>')
            end = original.index('</script>', start)
            template = original[:start]
            template = re.sub(r'\b(src|href)="(http://127\.0\.0\.1:8096/mixun/resources[^"\n]*)"', lambda m: ':' + m.group(1) + '="$resource(' + repr(m.group(2)[len(resource):].lstrip('/')) + ')"', template)
            template = expressions(template, True)
            script = expressions(original[start + len('<script>'):end])
            script = "\nimport { runtime, localResource } from '@/utils/runtime.js'\n" + script
            result = template + '<script>' + script + original[end:]
        else:
            result = expressions(original)
            if "from '@/utils/runtime.js'" not in result and "from './runtime.js'" not in result:
                result = "import { runtime, localResource } from '@/utils/runtime.js'\n" + result
        path.write_text(result, encoding='utf-8')
print('centralized endpoint literals')
