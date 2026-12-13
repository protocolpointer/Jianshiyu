# -*- coding: utf-8 -*-
"""改目标的起始日期，用于验证「保存目标不会重置起始日」。"""
import sqlite3
import sys

db, start = sys.argv[1], sys.argv[2]
conn = sqlite3.connect(db)
conn.execute("update goal set start_date = ?", (start,))
conn.commit()
print("now:", list(conn.execute("select * from goal")))
conn.close()
