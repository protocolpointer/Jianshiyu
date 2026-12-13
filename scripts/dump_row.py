# -*- coding: utf-8 -*-
"""把某一天的整行导出成 JSON，用于破坏性测试后恢复。"""
import json
import sqlite3
import sys

db, date, out = sys.argv[1], sys.argv[2], sys.argv[3]
conn = sqlite3.connect(db)
conn.row_factory = sqlite3.Row
row = conn.execute("select * from daily_log where date = ?", (date,)).fetchone()
if row is None:
    print("not found:", date)
    sys.exit(1)
data = dict(row)
with open(out, "w", encoding="utf-8") as f:
    json.dump(data, f, ensure_ascii=False)
print(json.dumps(data, ensure_ascii=False))
conn.close()
