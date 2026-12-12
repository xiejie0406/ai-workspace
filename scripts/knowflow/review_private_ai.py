"""只读检查私有AI成品与Spring7精确适配；不加载模型或执行来源代码。"""
from collections import Counter
import argparse
import hashlib
import json
from pathlib import Path
import struct
import zipfile

ROOT = Path(__file__).resolve().parents[2]
E = ROOT / "文档/项目/KnowFlow企业智能体项目/证据"
JAR = ROOT / "ruoyi-backend/ruoyi-knowflow/ai-compat/target/knowflow-ai-compat-3.9.2.jar"
SHIM = "cn/knowflow/vendor/http/HttpHeadersCompat"


def method_references(data):
    if data[:4] != b"\xca\xfe\xba\xbe":
        raise ValueError("invalid class")
    count = struct.unpack_from(">H", data, 8)[0]
    cp = [None] * count
    offset, number = 10, 1
    while number < count:
        tag = data[offset]
        offset += 1
        if tag == 1:
            size = struct.unpack_from(">H", data, offset)[0]
            offset += 2
            cp[number] = (tag, data[offset:offset + size].decode("utf-8", errors="replace"))
            offset += size
        elif tag in {3, 4}:
            offset += 4
        elif tag in {5, 6}:
            offset += 8
            number += 1
        elif tag in {7, 8, 16, 19, 20}:
            cp[number] = (tag, struct.unpack_from(">H", data, offset)[0])
            offset += 2
        elif tag in {9, 10, 11, 12, 17, 18}:
            cp[number] = (tag, *struct.unpack_from(">HH", data, offset))
            offset += 4
        elif tag == 15:
            offset += 3
        else:
            raise ValueError("unknown constant pool tag " + str(tag))
        number += 1
    results = []
    for item in cp:
        if item and item[0] in {10, 11}:
            owner = cp[cp[item[1]][1]][1]
            pair = cp[item[2]]
            results.append((owner, cp[pair[1]][1], cp[pair[2]][1]))
    return results


def main():
    global JAR
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--artifact', default=str(JAR))
    JAR = Path(parser.parse_args().artifact).resolve()
    fingerprint = hashlib.sha256(JAR.read_bytes()).hexdigest()
    report = {"date": "2026-12-06", "artifact": JAR.relative_to(ROOT).as_posix(), "sha256": fingerprint}
    with zipfile.ZipFile(JAR) as archive:
        names = [item.filename for item in archive.infolist() if item.filename.endswith(".class")]
        old, shim = [], []
        for name in names:
            references = method_references(archive.read(name))
            if ("org/springframework/http/HttpHeaders", "addAll", "(Lorg/springframework/util/MultiValueMap;)V") in references:
                old.append(name)
            if (SHIM, "addAll", "(Lorg/springframework/http/HttpHeaders;Ljava/lang/Object;)V") in references:
                shim.append(name)
        report.update(class_count=len(names), unexpected_class_namespaces=sorted({name.rsplit("/", 1)[0] for name in names if not name.startswith("cn/knowflow/vendor/")}), duplicate_class_entries=[name for name, count in Counter(names).items() if count > 1], maximum_base_class_major=max(int.from_bytes(archive.read(name)[6:8], "big") for name in names if not name.startswith("META-INF/versions/")), boot_auto_configuration_resources=[name for name in archive.namelist() if name in {"META-INF/spring.factories", "META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports"}], old_spring6_header_method_reference_classes=old, private_header_shim_reference_classes=shim, runtime_shim_present=SHIM + ".class" in names, build_tool_or_asm_classes=[name for name in names if name.startswith(("cn/knowflow/build/", "org/objectweb/asm/"))])
    assert report["class_count"] >= 1105
    assert not report["unexpected_class_namespaces"]
    assert not report["duplicate_class_entries"]
    assert report["maximum_base_class_major"] <= 61
    assert not report["boot_auto_configuration_resources"]
    assert not old
    assert report["runtime_shim_present"]
    assert "cn/knowflow/vendor/alibabaai/dashscope/api/DashScopeApi.class" in shim
    assert not report["build_tool_or_asm_classes"]
    assert hashlib.sha256(JAR.read_bytes()).hexdigest() == fingerprint, "artifact changed during audit"
    (E / "source-backend-artifact-review.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
