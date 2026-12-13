# -*- coding: utf-8 -*-
"""把超长的文本字段截断到指定长度（一次性清理）。"""
import sqlite3
import sys

db, limit = sys.argv[1], int(sys.argv[2])
conn = sqlite3.connect(db)
cur = conn.cursor()

for col in ("breakfast", "lunch", "dinner", "snack", "summary"):
    before = list(cur.execute(f"select count(*) from daily_log where length({col})>{limit}"))[0][0]
    if before:
        cur.execute(f"update daily_log set {col}=substr({col},1,{limit}) where length({col})>{limit}")
        print(f"{col}: 截断 {before} 行")

conn.commit()
print("最长总结:", list(cur.execute("select max(length(summary)) from daily_log"))[0][0])
conn.close()
