"""验证真实 Link Schema 资源可由原加载器读取，防止安装包漏文件。"""
import json
from pathlib import Path
import tomllib

from plugin.link.utils.json_schemas import read_json_schemas


def test_original_schema_loaders_have_packaged_resources():
    for kind in ("create_tool", "update_tool", "http_run", "tool_debug", "mcp_register"):
        getattr(read_json_schemas, f"load_{kind}_schema")()
        schema = json.loads(getattr(read_json_schemas, f"get_{kind}_schema")())
        assert isinstance(schema, dict)
        assert schema
    root = Path(__file__).resolve().parents[1]
    config = tomllib.loads((root / "pyproject.toml").read_text(encoding="utf-8"))
    assert "schema_files/*.json" in config["tool"]["setuptools"]["package-data"]["plugin.link.utils.json_schemas"]
