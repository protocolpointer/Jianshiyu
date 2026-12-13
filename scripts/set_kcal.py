# -*- coding: utf-8 -*-
"""给某一天设置各餐热量，用于验证总摄入计算。"""
import sqlite3
import sys

db, date, b, l, dn, s = sys.argv[1:7]
conn = sqlite3.connect(db)
conn.execute(
    "update daily_log set breakfast_kcal=?, lunch_kcal=?, dinner_kcal=?, snack_kcal=? where date=?",
    (int(b), int(l), int(dn), int(s), date),
)
conn.commit()
print(list(conn.execute(
    "select date, breakfast_kcal, lunch_kcal, dinner_kcal, snack_kcal from daily_log where date=?",
    (date,))))
conn.close()
