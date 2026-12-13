# -*- coding: utf-8 -*-
"""看最近几天的体重，确认「我的」页用的是哪一条。"""
import sqlite3
import sys

conn = sqlite3.connect(sys.argv[1])
rows = list(conn.execute(
    "select date, weight_kg from daily_log where weight_kg is not null order by date"))
print("有体重的天数:", len(rows))
for date, w in rows[-5:]:
    print(" ", date, w, "kg")
conn.close()
