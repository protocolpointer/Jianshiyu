# -*- coding: utf-8 -*-
"""把每个 xlsx 的表头、日期单元格原始类型、行数写成 UTF-8 文本，便于核对。"""
import sys
from pathlib import Path
from openpyxl import load_workbook

out_lines = []
for path in sorted(Path(sys.argv[1]).glob("*.xlsx")):
    wb = load_workbook(path, data_only=True)
    ws = wb[wb.sheetnames[0]]
    header = [("" if c is None else str(c)) for c in next(ws.iter_rows(min_row=1, max_row=1, values_only=True))]
    rows = list(ws.iter_rows(min_row=2, values_only=True))
    # 前 3 行的日期列：类型 + 值
    samples = []
    for r in rows[:3]:
        cell = r[0] if r else None
        samples.append(f"{type(cell).__name__}:{cell!r}")
    nonempty = sum(1 for r in rows if r and any(c not in (None, "") for c in r))
    out_lines.append(f"### {path.name}")
    out_lines.append(f"sheets={wb.sheetnames}")
    out_lines.append(f"header={header}")
    out_lines.append(f"rows_total={len(rows)} rows_nonempty={nonempty}")
    out_lines.append(f"date_samples={samples}")
    out_lines.append("")

Path(sys.argv[2]).write_text("\n".join(out_lines), encoding="utf-8")
print("ok")
