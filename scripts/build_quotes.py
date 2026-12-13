# -*- coding: utf-8 -*-
"""
把多份语录语料合并成 App 用的 Quotes.kt。

用法：
    python scripts/build_quotes.py 输出.kt 目标条数 语料1.txt 语料2.txt ...

为什么不能只按「首尾指纹」去重：
语料是模板生成的，经常只换一句话开头或中间的一个词，比如
    「300大卡,你要么少喝一杯,要么多走两站路。」
    「200大卡,你要么少喝一杯,要么多走两站路。」
首尾指纹完全不同，但读起来就是同一句。所以这里做的是真正的
近似去重：用字符二元组建索引，找出可能相似的老条目，再算编辑距离，
距离过近就不收。

流程：
  1. 解析 `N. 内容` 行，跳过标题与分隔线
  2. 长度 12–40 字、含中文、不含英文单词或链接
  3. 精确去重
  4. 多份语料交替展开，保证每份都占一定比例
  5. 贪心挑入：与已选中的条目足够相似就跳过
"""
import re
import sys
from collections import defaultdict
from pathlib import Path

out_path = Path(sys.argv[1])
target = int(sys.argv[2])
sources = [Path(p) for p in sys.argv[3:]]

# 相似判定阈值
MAX_DISTANCE = 7      # 编辑距离小于等于这个值，视为同一句
MIN_SHARED_BIGRAMS = 3  # 至少共享多少个二元组才值得细比
PREFIX_LEN = 7          # 开头相同的字数达到这个值，视为同一句式
SUFFIX_LEN = 7          # 结尾相同的字数达到这个值，也视为同一句式

HANDWRITTEN = [
    "今天少吃一口，明天镜子会谢谢你。",
    "不是不能吃，是别一次吃完。",
    "饿不是敌人，馋才是。",
    "体重会骗人，腰围不会。",
    "慢一点没关系，别停。",
    "你不需要完美的一天，只需要别断。",
    "吃得干净，比吃得少更管用。",
    "今天多走两千步，比发誓练两小时靠谱。",
    "三天打鱼两天晒网，也胜过一直不下水。",
    "秤上的数字是结果，不是判决。",
    "一口一口吃上去的，就一口一口减下来。",
    "别为了一顿饭，否掉一整个月。",
    "睡前有点饿，是身体在动老本。",
    "记下来，比记在脑子里有用。",
    "你已经开始了，很多人还在挑日子。",
    "平台期不是失败，是身体在适应。",
    "少喝一瓶饮料，等于少跑三公里。",
    "想吃就吃，记得记下来。",
    "衣服松一点，比体重轻一斤更值得高兴。",
    "今天不想动，那就少吃一点。",
    "腰围少一寸，比体重少两斤实在。",
    "记录不是为了自责，是为了看清。",
    "一顿饭毁不了，二十顿也救不了。",
    "你对抗的不是食物，是习惯。",
    "掉秤慢的人，往往掉得久。",
    "先吃完，再决定要不要加。",
    "饿的时候做的决定，通常不聪明。",
    "每天进步一点点，一年后就是另一个人。",
    "别拿自己和别人比，你跟的是昨天的你。",
    "撑过去的那几天，才是真的在减。",
    "睡够七小时，比少吃一顿更减脂。",
    "肉是一口一口长的，也会一口一口掉。",
    "今天写一句，明天就不会断。",
    "出汗不等于减脂，缺口才等于。",
    "想吃的时候先喝杯水，等十分钟。",
    "保持，比冲刺难，也比冲刺有用。",
    "你不是在挨饿，你是在换一种活法。",
    "目标不是瘦，是能一直瘦下去。",
    "一次记录不算什么，一百次算。",
    "允许偶尔失手，不允许一直放弃。",
]


def levenshtein(a: str, b: str, cap: int) -> int:
    """带提前剪枝的编辑距离；超过 cap 就不再细算。"""
    if abs(len(a) - len(b)) > cap:
        return cap + 1
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        cur = [i]
        best = i
        for j, cb in enumerate(b, 1):
            v = min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (ca != cb))
            cur.append(v)
            if v < best:
                best = v
        if best > cap:
            return cap + 1
        prev = cur
    return prev[-1]


def bigrams(s: str) -> set:
    return {s[i:i + 2] for i in range(len(s) - 1)}


def parse(path: Path):
    text = path.read_text(encoding="utf-8-sig")
    pool, seen = [], set()
    for line in text.splitlines():
        line = line.strip()
        m = re.match(r"^\d+[.、]\s*(.+)$", line)
        if not m:
            continue
        item = m.group(1).strip().strip('"“”')
        if not (12 <= len(item) <= 40):
            continue
        if not re.search(r"[\u4e00-\u9fff]", item):
            continue
        if re.search(r"[A-Za-z]{3,}|https?://", item):
            continue
        if item in seen:
            continue
        seen.add(item)
        pool.append(item)
    return pool


class NearDuplicateFilter:
    """贪心近似去重：靠二元组倒排索引找候选，再算编辑距离。"""

    def __init__(self):
        self.items = []
        self.index = defaultdict(list)
        self.prefixes = set()
        self.suffixes = set()

    def add(self, item: str) -> bool:
        # 复合句常常只有后半句不同，比如
        # 「从躺着到站起来,就是全部的开始。你练了多少…」与
        # 「从躺着到站起来,就是全部的开始。哪怕今天…」
        # 编辑距离不小，但开头一模一样，读起来就是同一句
        if item[:PREFIX_LEN] in self.prefixes:
            return False
        if item[-SUFFIX_LEN:] in self.suffixes:
            return False
        grams = bigrams(item)
        shared = defaultdict(int)
        for g in grams:
            for idx in self.index.get(g, ()):
                shared[idx] += 1
        for idx, count in shared.items():
            if count >= MIN_SHARED_BIGRAMS:
                if levenshtein(item, self.items[idx], MAX_DISTANCE) <= MAX_DISTANCE:
                    return False
        self.items.append(item)
        self.prefixes.add(item[:PREFIX_LEN])
        self.suffixes.add(item[-SUFFIX_LEN:])
        position = len(self.items) - 1
        for g in grams:
            self.index[g].append(position)
        return True


def main():
    pools = []
    for src in sources:
        got = parse(src)
        print(f"{src.name}: 解析出 {len(got)} 条")
        pools.append(got)

    # 交替展开，避免某份语料霸占前面
    ordered, cursor = [], 0
    while any(cursor < len(p) for p in pools):
        for pool in pools:
            if cursor < len(pool):
                ordered.append(pool[cursor])
        cursor += 1
    print(f"候选合计 {len(ordered)} 条")

    f = NearDuplicateFilter()
    # 手写条目先进去占位，避免语料里出现近似句
    for q in HANDWRITTEN:
        f.add(q)

    picked = []
    for item in ordered:
        if len(picked) >= target:
            break
        if f.add(item):
            picked.append(item)
    print(f"近似去重后取用 {len(picked)} 条")
    print(f"最终 {len(picked) + len(HANDWRITTEN)} 条（手写 {len(HANDWRITTEN)} + 语料 {len(picked)}）")

    def esc(s):
        return s.replace("\\", "\\\\").replace('"', '\\"')

    handwritten = ",\n".join(f'        "{esc(q)}"' for q in HANDWRITTEN)
    corpus = ",\n".join(f'        "{esc(q)}"' for q in picked)

    content = f'''package com.fatloss.diary.ui.quotes

import java.time.LocalDate

/**
 * 语录库。
 *
 * 前 40 条是手写的（语气更口语、句式更杂），后面是从外部语料筛出来的：
 * 精确去重 + 近似去重（编辑距离）+ 多份语料交替取样。
 * 筛选规则见 docs/语录来源说明.md。
 *
 * 这个文件由 scripts/build_quotes.py 生成，别手改。
 */
object Quotes {{

    val all: List<String> = listOf(
        // ---------- 手写 ----------
{handwritten},
        // ---------- 语料筛选 ----------
{corpus}
    )

    /** 同一天固定一句话，跨天自动换。 */
    fun forDate(date: LocalDate): String =
        all[Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()]

    /** 「换一句」：顺序取下一句，保证一定不同。 */
    fun next(current: String): String {{
        val index = all.indexOf(current)
        return if (index < 0) all.first() else all[(index + 1) % all.size]
    }}
}}
'''
    out_path.write_text(content, encoding="utf-8")
    print(f"已写入 {out_path}")


main()
