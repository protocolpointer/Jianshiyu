# -*- coding: utf-8 -*-
"""把 SQL 脚本灌进数据库文件。"""
import sqlite3
import sys

db_path, sql_path = sys.argv[1], sys.argv[2]
sql = open(sql_path, encoding="utf-8").read()

conn = sqlite3.connect(db_path)
conn.executescript(sql)
conn.commit()

cur = conn.cursor()
rows = list(cur.execute("select date, weight_kg from daily_log order by date"))
months = {}
for date, _ in rows:
    months[date[:7]] = months.get(date[:7], 0) + 1
print("total:", len(rows))
print("by month:", dict(sorted(months.items())))
print("range:", rows[0][0], "->", rows[-1][0])
conn.close()
