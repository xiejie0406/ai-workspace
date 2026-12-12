"""只读解析当前 Codex 配置中的官方浏览器客户端与初始化代码。"""

import argparse
import json
from pathlib import Path
import sys
import tomllib


def resolve_browser_runtime(config_path: Path) -> dict:
    #读取当前用户配置中的可信浏览器服务
    configuration = tomllib.loads(config_path.read_text(encoding="utf-8-sig"))
    environment = configuration["mcp_servers"]["node_repl"]["env"]
    services = json.loads(environment["NODE_REPL_TRUSTED_SERVICES"])
    service_path = Path(services["browser"])
    if not service_path.is_absolute():
        raise ValueError("已配置的 browser 服务路径必须是绝对路径")

    #校验同一插件内的客户端与必要文档
    client_path = service_path.with_name("browser-client.mjs")
    documents_path = service_path.parent.parent / "docs"
    api_path = documents_path / "api.json"
    troubleshooting_path = documents_path / "chrome-troubleshooting.md"
    for required_path in (service_path, client_path, api_path, troubleshooting_path):
        if not required_path.is_file():
            raise FileNotFoundError(f"浏览器运行时文件不存在: {required_path}")

    #生成只供可信 Node REPL 执行的初始化代码
    client_uri = json.dumps(client_path.as_uri())
    bootstrap_code = (
        "var { setupBrowserRuntime: setupChromeSkillRuntime } = "
        f"await import({client_uri});\n"
        "var chromeSkillAgent = await setupChromeSkillRuntime();"
    )
    return {
        "clientModuleUri": client_path.as_uri(),
        "apiReferencePath": str(api_path),
        "chromeTroubleshootingPath": str(troubleshooting_path),
        "bootstrapCode": bootstrap_code,
    }


def main() -> int:
    #从技能所属的 Codex 用户目录解析配置(支持指定配置进行离线验证)
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--config",
        type=Path,
        default=Path(__file__).resolve().parents[3] / "config.toml",
    )
    arguments = parser.parse_args()
    try:
        runtime = resolve_browser_runtime(arguments.config)
    except (OSError, ValueError, KeyError, TypeError) as error:
        print(f"浏览器运行时解析失败: {error}", file=sys.stderr)
        return 1
    print(json.dumps(runtime, ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
