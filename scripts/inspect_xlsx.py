# -*- coding: utf-8 -*-
"""打印 xlsx 的工作表名与前几行，用来确认列结构。"""
import sys
from pathlib import Path
from openpyxl import load_workbook

for path in sys.argv[1:]:
    p = Path(path)
    wb = load_workbook(p, data_only=True, read_only=True)
    print(f"===== {p.name} =====")
    print("sheets:", wb.sheetnames)
    ws = wb[wb.sheetnames[0]]
    print(f"dims: {ws.max_row} rows x {ws.max_column} cols")
    for i, row in enumerate(ws.iter_rows(min_row=1, max_row=8, values_only=True), start=1):
        cells = [("" if c is None else str(c)) for c in row]
        print(f"  r{i}: {cells}")
    wb.close()
