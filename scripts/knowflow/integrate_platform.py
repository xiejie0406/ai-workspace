"""最小共享配置接入；保留当前磁盘中其他项目的修改。"""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[2]
config = ROOT / 'ruoyi-backend/ruoyi-admin/src/main/resources/application.yml'
text = config.read_text(encoding='utf-8')
lines = text.splitlines(keepends=True)
for index, line in enumerate(lines):
    if line.lstrip().startswith('import:') and 'optional:classpath:application-' in line:
        if 'application-knowflow.yml' not in line:
            lines[index] = line.rstrip('\r\n') + ',optional:classpath:application-knowflow.yml\n'
        break
else:
    raise RuntimeError('未找到若依现有config import入口，停止而不是追加第二套spring配置')
config.write_text(''.join(lines), encoding='utf-8')

package_path = ROOT / 'frontend/admin-web/package.json'
package = json.loads(package_path.read_text(encoding='utf-8'))
package['scripts']['typecheck:knowflow'] = 'vue-tsc --noEmit --project tsconfig.knowflow.json'
package['scripts']['test:unit:knowflow'] = 'vitest run --config vitest.knowflow.config.js'
package_path.write_text(json.dumps(package, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print('KnowFlow config import and scoped check scripts integrated')
