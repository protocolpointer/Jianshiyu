# -*- coding: utf-8 -*-
"""
按用户真实表格的形状造一个脱敏样本：
  日期 | 时间 | 体重/斤 | 备注
既有 Excel 序列号日期，也有「5月10号」这种不带年份的写法，
还有只填日期、其余全空的行（导入时应当被跳过）。
用于 JVM 单测与设备上的 instrumented 测试。
"""
import sys
from pathlib import Path

from openpyxl import Workbook

out = Path(sys.argv[1])
out.parent.mkdir(parents=True, exist_ok=True)

wb = Workbook()
ws = wb.active
ws.title = "Sheet1"

ws.append(["日期", "时间", "体重/斤", "备注"])
ws.append(["5月10号", "20:27", 193.6, "走了4公里"])
ws.append(["5月11号", "08:34", 191.4, ""])
ws.append([46174, "07:50", 183.2, "第一行\n第二行"])
ws.append([46175, "08:10", "", "没称但记一句"])
ws.append([46176, "", "", ""])          # 只有日期，应被跳过
ws.append(["", "", "", ""])

wb.save(out)
print(f"written {out}")
