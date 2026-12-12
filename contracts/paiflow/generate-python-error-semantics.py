"""从保留的原Python错误枚举/转换函数生成中心只读兼容元数据，不导入执行器。"""
import ast
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "python/paiflow-runtime/workflow/exception/errors"


def enumeration(filename, name):
    tree = ast.parse((SOURCE / filename).read_text(encoding="utf-8"))
    cls = next(n for n in tree.body if isinstance(n, ast.ClassDef) and n.name == name)
    return {n.targets[0].id: ast.literal_eval(n.value) for n in cls.body
            if isinstance(n, ast.Assign) and isinstance(n.value, ast.Tuple)}


def generate():
    codes = enumeration("err_code.py", "CodeEnum")
    third = enumeration("third_api_code.py", "ThirdApiCodeEnum")
    tree = ast.parse((SOURCE / "code_convert.py").read_text(encoding="utf-8"))
    cls = next(n for n in tree.body if isinstance(n, ast.ClassDef) and n.name == "CodeConvert")
    mappings = {}
    for fn in cls.body:
        if not isinstance(fn, ast.FunctionDef):
            continue
        match = next((n for n in fn.body if isinstance(n, ast.Match)), None)
        if match is None:
            continue
        mapping = {}
        for case in match.cases:
            ret = next(n for n in case.body if isinstance(n, ast.Return))
            target = ret.value.attr
            assert target in codes
            if isinstance(case.pattern, ast.MatchValue):
                ref = case.pattern.value
                assert isinstance(ref, ast.Attribute) and ref.attr == "code"
                mapping[str(third[ref.value.attr][0])] = target
            else:
                assert isinstance(case.pattern, ast.MatchAs) and case.pattern.name is None
                mapping["default"] = target
        mappings[fn.name] = mapping
    result = {"sourceHashes": {p.name: hashlib.sha256(p.read_bytes()).hexdigest()
                               for p in (SOURCE / "err_code.py", SOURCE / "third_api_code.py", SOURCE / "code_convert.py")},
              "codes": {name: {"code": value[0], "message": value[1]} for name, value in codes.items()},
              "mappings": mappings}
    return json.dumps(result, ensure_ascii=False, indent=2) + "\n"


if __name__ == "__main__":
    destination = ROOT / "ruoyi-backend/ruoyi-paiflow/src/main/resources/paiflow/python-error-semantics.json"
    destination.write_text(generate(), encoding="utf-8")
    print(destination.relative_to(ROOT))
