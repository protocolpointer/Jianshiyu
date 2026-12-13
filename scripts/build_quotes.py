# -*- coding: utf-8 -*-
"""
从 10000 条语录里挑一批放进 App。

这套语录是按模板批量生成的，所以要做三件事：
  1. 去掉原始编号、BOM、空行
  2. 精确去重
  3. 控制「近重复」：同一模板换个词就会生成几十条，
     用「前 6 字 + 后 5 字」做指纹，每类最多留 2 条
再按长度筛掉太短的，最后均匀取样，保证覆盖到不同主题段。
"""
import re
import sys
from pathlib import Path

src = Path(sys.argv[1])
dst = Path(sys.argv[2])
limit = int(sys.argv[3]) if len(sys.argv) > 3 else 600

raw = src.read_text(encoding="utf-8-sig").splitlines()

items = []
for line in raw:
    line = line.strip()
    m = re.match(r"^\d+[.、]\s*(.+)$", line)
    if not m:
        continue
    text = m.group(1).strip().strip('"“”')
    if not (12 <= len(text) <= 40):
        continue
    # 只要中文为主的内容，挡掉纯符号或夹杂英文单词的
    if not re.search(r"[\u4e00-\u9fff]", text):
        continue
    if re.search(r"[A-Za-z]{3,}|https?://", text):
        continue
    items.append(text)

print(f"解析出 {len(items)} 条")

# 精确去重（保持原顺序）
seen = set()
unique = []
for t in items:
    if t not in seen:
        seen.add(t)
        unique.append(t)
print(f"精确去重后 {len(unique)} 条")

# 近重复控制
signature_count = {}
picked = []
for t in unique:
    sig = t[:6] + "|" + t[-5:]
    n = signature_count.get(sig, 0)
    if n >= 2:
        continue
    signature_count[sig] = n + 1
    picked.append(t)
print(f"近重复控制后 {len(picked)} 条")

# 均匀取样，覆盖前后各段
if len(picked) > limit:
    step = len(picked) / limit
    sampled = [picked[int(i * step)] for i in range(limit)]
else:
    sampled = picked

print(f"最终 {len(sampled)} 条")
for t in sampled[:8]:
    print("  ", t)

def kotlin_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"')

body = ",\n".join(f'        "{kotlin_escape(t)}"' for t in sampled)

content = f'''package com.fatloss.diary.ui.quotes

import java.time.LocalDate

/**
 * 语录库。
 *
 * 前 40 条是手写的（语气更口语、句式更杂），
 * 后面是从 10000 条模板语录里筛出来的：去重 + 近重复控制 + 均匀取样。
 * 语料来源见 docs/语录来源说明.md。
 */
object Quotes {{

    val all: List<String> = listOf(
        // ---------- 手写 ----------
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
        // ---------- 语料筛选 ----------
{body}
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

dst.parent.mkdir(parents=True, exist_ok=True)
dst.write_text(content, encoding="utf-8")
print(f"已写入 {dst}（{len(sampled) + 40} 条）")
