# -*- coding: utf-8 -*-
"""
生成 xlsx 测试样本，供 JVM 单测使用。

刻意覆盖几种容易翻车的情况：
  - 表头是中文且带单位（体重(斤)）
  - 日期既有字符串也有真正的 Excel 日期（序列号）
  - 单元格文本里带逗号和换行
  - 第二张表是干扰项，解析时不该被读到
"""
import sys
from datetime import date
from pathlib import Path

from openpyxl import Workbook

out = Path(sys.argv[1])
out.parent.mkdir(parents=True, exist_ok=True)

wb = Workbook()
ws = wb.active
ws.title = "记录"

ws.append(["日期", "体重(斤)", "早餐", "午餐", "晚餐", "加餐", "总结"])
ws.append(["2026-12-01", 163.0, "两个鸡蛋", "鸡胸肉饭", "青菜", "", "开始减脂"])
ws.append([date(2026, 12, 2), 162.4, "燕麦, 牛奶", "牛肉面", "水果", "酸奶", "第一行\n第二行"])
ws.append(["2026/12/3", 162.0, "包子", "自选菜", "鸡蛋汤", "", ""])
ws.append(["", "", "", "", "", "", ""])
ws.append(["不是日期", 99, "x", "y", "z", "", ""])

second = wb.create_sheet("干扰表")
second.append(["日期", "体重(斤)", "早餐"])
second.append(["2020-01-01", 200.0, "不该被读到"])

wb.save(out)
print(f"written {out}")
