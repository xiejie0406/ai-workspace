"""本机对话预览的单次进程入口。以 UTF-8 JSON 通过标准输入输出交换数据。"""

import asyncio
import json
import re
import sys
from datetime import UTC, datetime, timedelta
from decimal import Decimal
from hashlib import sha256
from typing import Annotated, Literal
from uuid import uuid4

from pydantic import Field, StringConstraints, ValidationError

from fashion_ai.application.demo_provider import (
    DemoProductAttributeSuggester,
    DemoRequirementAnalyzer,
    DemoSelectionRanker,
)
from fashion_ai.domain.models import (
    ProductAttributeSuggestionRequest,
    RequirementAnalysisRequest,
    SelectionStylingRequest,
    StrictModel,
)

_Message = Annotated[
    str, StringConstraints(strip_whitespace=True, min_length=1, max_length=1000)
]
_SEASON = re.compile(r"[春夏秋冬]季|四季")
_QUANTITY = re.compile(r"(?<![\d.])([1-9]\d{0,4}|100000)\s*套")
_AMOUNT = r"\s*[¥￥]?\s*([1-9]\d{0,7}(?:\.\d{1,2})?)\s*元"
_BUDGET_PREFIX = r"\s*(?:预算)?\s*(?:为|在|改成|改为|调整为|调整到|不超过|上限|[:：])?"
_PER_SET_BUDGET = re.compile(r"(?:每套|单套)" + _BUDGET_PREFIX + _AMOUNT)
_TOTAL_BUDGET = re.compile(r"总预算" + _BUDGET_PREFIX + _AMOUNT)
_PRODUCT_REF = re.compile(r"\bDEMO-(?:JACKET|PANTS|HAT|SHOES)\b")
_CATALOG = (
    ("上衣", "DEMO-JACKET", "加绒工装外套", "BLACK", "黑色", 16_800),
    ("裤子", "DEMO-PANTS", "深灰工装裤", "GRAY", "灰色", 11_000),
    ("帽子", "DEMO-HAT", "黑色工装帽", "BLACK", "黑色", 3_500),
    ("鞋", "DEMO-SHOES", "黑色工装鞋", "BLACK", "黑色", 15_000),
)


class DialoguePreviewRequest(StrictModel):
    capability: Literal["requirement", "product", "styling"]
    message: _Message
    context: Annotated[list[_Message], Field(max_length=6)] = Field(
        default_factory=list
    )


def _envelope() -> dict[str, str]:
    request_id = str(uuid4())
    return {
        "version": "1.0",
        "request_id": request_id,
        "run_id": request_id,
        "idempotency_key": f"preview:{request_id}",
        "deadline_at": (datetime.now(UTC) + timedelta(seconds=30)).isoformat(),
    }


def _last_match(pattern: re.Pattern[str], text: str) -> str | None:
    matches = list(pattern.finditer(text))
    return matches[-1].group(pattern.groups) if matches else None


def _tier(categories: list[str]) -> dict:
    return {
        "category_count": len(categories),
        "candidate_count": 1,
        "slots": [
            {"slot_index": index, "category": category, "required": True}
            for index, category in enumerate(categories, 1)
        ],
    }


async def evaluate(request: DialoguePreviewRequest) -> dict:
    conversation = "\n".join([*request.context, request.message])
    quantity = _last_match(_QUANTITY, conversation)
    season = _last_match(_SEASON, conversation)
    budget = _last_match(_PER_SET_BUDGET, conversation)
    budget_minor = int(Decimal(budget) * 100) if budget else None
    envelope = _envelope()
    if request.capability == "requirement":
        total_budget = _last_match(_TOTAL_BUDGET, conversation)
        constraints = [
            {
                "basis": basis,
                "currency": "CNY",
                "minimum_minor": amount,
                "maximum_minor": amount,
                "includes_fees": False,
            }
            for basis, amount in (
                ("per_set", budget_minor),
                ("total", int(Decimal(total_budget) * 100) if total_budget else None),
            )
            if amount is not None
        ]
        command = RequirementAnalysisRequest.model_validate(
            {
                **envelope,
                "input": {
                    "customer_ref": "LOCAL-DEMO",
                    "source_text": ("本机演示需求：" + conversation[-1993:]),
                    "known_requirements": {
                        "set_count": int(quantity) if quantity else None,
                        "season": season,
                        "budget_constraints": constraints,
                    },
                },
            }
        )
        result = (await DemoRequirementAnalyzer().analyze(command)).model_dump(
            mode="json"
        )
        if quantity is None:
            result["draft"]["set_count"] = None
            result["unresolved_questions"].append("请补充团购套数。")
        if budget_minor is None:
            result["unresolved_questions"].append("请补充每套预算。")
    elif request.capability == "product":
        product_ref = _last_match(_PRODUCT_REF, conversation.upper())
        category, ref, name, color_code, color, _ = next(
            (item for item in _CATALOG if item[1] == product_ref), _CATALOG[0]
        )
        command = ProductAttributeSuggestionRequest.model_validate(
            {
                **envelope,
                "input": {
                    "product_ref": ref,
                    "product_row_version": 1,
                    "current_attributes": {
                        "source_ref": "LOCAL-DEMO",
                        "sku_ref": ref,
                        "name": name,
                        "category_code": category,
                        "color_code": color_code,
                        "color_name": color,
                        "season": season or "冬季",
                        "tags": ["工装"],
                    },
                },
            }
        )
        result = (await DemoProductAttributeSuggester().suggest(command)).model_dump(
            mode="json"
        )
    else:
        categories = [item[0] for item in _CATALOG if item[0] in conversation]
        if not categories:
            categories = ["上衣", "裤子"]
        candidates = [
            {
                "candidate_ref": ref,
                "category_code": category,
                "source_ref": "LOCAL-DEMO",
                "style_ref": ref,
                "color_code": color_code,
                "color_name": color,
                "product_name": name,
                "season": "冬季",
                "tags": ["工装"],
                "conservative_unit_price_minor": price,
                "total_available_qty": 120,
                "visual_hash": sha256(ref.encode()).hexdigest(),
                "variants": [
                    {
                        "product_ref": ref,
                        "product_row_version": 1,
                        "sku_ref": ref,
                        "size_code": "M",
                        "unit_price_minor": price,
                        "available_qty": 120,
                    }
                ],
            }
            for category, ref, name, color_code, color, price in _CATALOG
        ]
        command = SelectionStylingRequest.model_validate(
            {
                **envelope,
                "input": {
                    "quote_ref": "LOCAL-DEMO",
                    "quote_row_version": 1,
                    "selection_mode": "independent",
                    "requested_qty": int(quantity or 1),
                    "budget_maximum_per_set_minor": budget_minor,
                    "requirements": {},
                    "tiers": [_tier(categories)],
                    "frozen_candidates": candidates,
                    "candidate_set_hash": sha256(
                        b"local-dialogue-fixtures-v1"
                    ).hexdigest(),
                },
            }
        )
        result = (await DemoSelectionRanker().rank(command)).model_dump(mode="json")
        names = {item[1]: item[2] for item in _CATALOG}
        for tier in result["tiers"]:
            if command.input.requested_qty > 120:
                tier["combinations"] = []
                tier["shortage_reasons"] = ["本机演示候选的可用数量小于所需套数。"]
            for combination in tier["combinations"]:
                for item in combination["items"]:
                    item["product_name"] = names[item["candidate_ref"]]
    return {"mode": "demo", "result": result}


def main() -> int:
    try:
        request = DialoguePreviewRequest.model_validate_json(
            sys.stdin.buffer.read(131_073)
        )
        response = asyncio.run(evaluate(request))
    except (ValidationError, ValueError, OverflowError):
        sys.stderr.buffer.write("对话测试输入未通过校验。\n".encode())
        return 2
    sys.stdout.buffer.write(json.dumps(response, ensure_ascii=False).encode() + b"\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
