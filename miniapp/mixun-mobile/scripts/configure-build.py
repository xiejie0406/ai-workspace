import json
from pathlib import Path
root = Path(__file__).resolve().parents[1]
if (root / 'package.json').exists() and json.loads((root / 'package.json').read_text(encoding='utf-8')).get('name') == 'mixun-mobile':
    raise SystemExit('目标构建已配置，拒绝覆盖当前依赖与检查命令。')
version = '3.0.0-5020420260813001'
package = {
 'name':'mixun-mobile', 'version':'0.1.0', 'private':True,
 'scripts': {'dev:h5':'cross-env UNI_INPUT_DIR=. uni -p h5 --port 9096', 'build:h5':'cross-env UNI_INPUT_DIR=. uni build -p h5', 'build:mp-weixin':'cross-env UNI_INPUT_DIR=. uni build -p mp-weixin', 'check:import':'python scripts/verify-import.py', 'refresh:import':'python scripts/refresh-import-manifest.py'},
 'dependencies': {**{f'@dcloudio/{p}':version for p in ['uni-app','uni-components','uni-h5','uni-mp-weixin']}, 'crypto-js':'4.2.0','html2canvas':'1.4.1','image-tools':'1.4.0','vue':'3.4.21','vue-i18n':'9.14.5','vuex':'4.1.0'},
 'devDependencies': {'@dcloudio/types':'3.4.31','@dcloudio/vite-plugin-uni':version,'cross-env':'7.0.3','sass':'1.77.8','vite':'5.2.8'}
}
(root / 'package.json').write_text(json.dumps(package, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
