"""验证 Java 所调用的本机对话进程输入输出。"""

import json
import os
import subprocess
import sys
from pathlib import Path


def _preview(capability: str, message: str, *context: str) -> dict:
    source = Path(__file__).resolve().parents[1] / "src"
    child = subprocess.run(
        [sys.executable, "-P", "-m", "fashion_ai.dialogue_preview"],
        input=json.dumps(
            {"capability": capability, "message": message, "context": list(context)}
        ).encode(),
        capture_output=True,
        check=True,
        timeout=10,
        env={**os.environ, "PYTHONPATH": str(source)},
    )
    assert not child.stderr
    response = json.loads(child.stdout)
    assert response["mode"] == "demo"
    return response["result"]


def test_requirement_followup_replaces_quantity_and_retains_season_and_budget() -> None:
    draft = _preview(
        "requirement", "改成120套", "100套冬季工装，每套预算300元，总预算30000元"
    )["draft"]
    assert draft["set_count"] == 120
    assert draft["season"] == "冬季"
    assert {
        limit["basis"]: limit["maximum_minor"] for limit in draft["budget_constraints"]
    } == {"per_set": 30_000, "total": 3_000_000}


def test_selection_respects_budget_for_named_demo_catalog() -> None:
    first = "给100套冬季工装搭配上衣和裤子，每套预算300元"
    first_tier = _preview("styling", first)["tiers"][0]
    combo = first_tier["combinations"][0]
    assert combo["conservative_unit_price_minor"] == 27_800
    assert [item["product_name"] for item in combo["items"]] == [
        "加绒工装外套",
        "深灰工装裤",
    ]
    cheaper_tier = _preview("styling", "每套预算调整为200元", first)["tiers"][0]
    assert cheaper_tier["combinations"] == []
    assert cheaper_tier["shortage_reasons"]


def test_product_followup_selects_the_latest_sample_sku() -> None:
    result = _preview("product", "改看 DEMO-HAT", "看看 DEMO-JACKET 的商品属性")
    assert result["draft"]["product_ref"] == "DEMO-HAT"
    assert result["draft"]["category_code"] == "帽子"
    assert result["human_confirmation_required"] is True
