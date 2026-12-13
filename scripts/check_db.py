# -*- coding: utf-8 -*-
"""导入后核对数据库。"""
import sqlite3
import sys

conn = sqlite3.connect(sys.argv[1])
cur = conn.cursor()

rows = list(cur.execute(
    "select date, weight_kg, summary from daily_log order by date"))
print("total rows:", len(rows))
print("date range:", rows[0][0] if rows else "-", "->", rows[-1][0] if rows else "-")

months = {}
for date, weight, _ in rows:
    months[date[:7]] = months.get(date[:7], 0) + 1
print("by month:", dict(sorted(months.items())))

print("\nfirst 5:")
for r in rows[:5]:
    print("  ", r[0], r[1], (r[2] or "")[:20])

may = [r for r in rows if r[0].startswith("2026-05")]
print("\nmay count:", len(may))
if may:
    print("  first:", may[0])
conn.close()
