# -*- coding: utf-8 -*-
"""检查各文本字段的长度，用于验证 512 字上限。"""
import sqlite3
import sys

conn = sqlite3.connect(sys.argv[1])
cur = conn.cursor()

rows = list(cur.execute(
    "select date, length(breakfast), length(lunch), length(dinner), "
    "length(snack), length(summary) from daily_log "
    "order by length(summary) desc, date desc limit 5"))

print("date         | 早 | 午 | 晚 | 加 | 总结")
for date, b, l, d, s, sm in rows:
    print(f"{date} | {b:3d} | {l:3d} | {d:3d} | {s:3d} | {sm}")

longest = list(cur.execute("select max(length(summary)) from daily_log"))[0][0]
print("最长总结:", longest)
print("超过 512 的字段数:", list(cur.execute(
    "select count(*) from daily_log where length(breakfast)>512 or length(lunch)>512 "
    "or length(dinner)>512 or length(snack)>512 or length(summary)>512"))[0][0])
conn.close()
