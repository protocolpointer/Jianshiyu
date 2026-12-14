# -*- coding: utf-8 -*-
"""
试火山方舟的豆包视觉模型：给一张图，要一份结构化的热量分析。

用法：
    set ARK_API_KEY=...           （不要写进代码）
    python scripts/try_ark_food.py <本地图片路径或URL> [--no-reasoning]

只用于本机验证接口与返回格式，不参与 App 打包。
"""
import base64
import json
import os
import sys
import time
import urllib.request
from pathlib import Path

API = "https://ark.cn-beijing.volces.com/api/v3/responses"
MODEL = "doubao-seed-2-1-pro-260915"

PROMPT = """你是饮食热量分析助手。看这张照片，识别里面的食物，并按下面的 JSON 返回，不要输出别的内容：
{"foods":[{"name":"食物名","portion":"数量（约多少g/ml）","kcal":数字}],"total_kcal":数字,"note":"一句话提醒"}
规则：
- portion 必须同时写数量和大约重量，如「1盘（约250g）」「1个（约50g）」「1碗（约250ml）」；只知道数量时也要给一个估算克数
- 只能填你能从图里看到的食物，看不清就把 portion 写成"看不清"，kcal 给保守估计
- 没有食物就返回 {"foods":[],"total_kcal":0,"note":"图中没有食物"}
- 中文回答，kcal 只写数字"""


def build_image_part(source: str) -> dict:
    if source.startswith("http://") or source.startswith("https://"):
        return {"type": "input_image", "image_url": source}
    data = Path(source).read_bytes()
    b64 = base64.b64encode(data).decode()
    mime = "image/png" if source.lower().endswith(".png") else "image/jpeg"
    return {"type": "input_image", "image_url": f"data:{mime};base64,{b64}"}


def main():
    key = os.environ.get("ARK_API_KEY")
    if not key:
        print("缺少 ARK_API_KEY 环境变量")
        sys.exit(1)

    source = sys.argv[1]
    disable_reasoning = "--no-reasoning" in sys.argv

    body = {
        "model": MODEL,
        "input": [
            {
                "role": "user",
                "content": [
                    build_image_part(source),
                    {"type": "input_text", "text": PROMPT},
                ],
            }
        ],
    }
    if disable_reasoning:
        body["thinking"] = {"type": "disabled"}

    payload = json.dumps(body).encode()
    req = urllib.request.Request(
        API,
        data=payload,
        headers={
            "Authorization": f"Bearer {key}",
            "Content-Type": "application/json",
        },
        method="POST",
    )

    started = time.time()
    try:
        with urllib.request.urlopen(req, timeout=90) as resp:
            raw = resp.read().decode()
    except urllib.error.HTTPError as e:
        print("HTTP", e.code, e.read().decode()[:800])
        return
    elapsed = time.time() - started

    data = json.loads(raw)
    usage = data.get("usage", {})
    texts = []
    for item in data.get("output", []):
        if item.get("type") == "message":
            for c in item.get("content", []):
                if c.get("type") == "output_text":
                    texts.append(c.get("text", ""))

    print(f"耗时 {elapsed:.1f}s，token: {usage.get('total_tokens')}")
    print("--- 模型回答 ---")
    print("\n".join(texts))

    if "--out" in sys.argv:
        out_path = sys.argv[sys.argv.index("--out") + 1]
        Path(out_path).write_text("\n".join(texts), encoding="utf-8")


main()
