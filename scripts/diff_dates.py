# -*- coding: utf-8 -*-
"""对比两个库里存在的日期，找出被删掉/新增的。"""
import sqlite3
import sys

a, b = sys.argv[1], sys.argv[2]
da = {r[0] for r in sqlite3.connect(a).execute("select date from daily_log")}
db = {r[0] for r in sqlite3.connect(b).execute("select date from daily_log")}
print("只在", a, ":", sorted(da - db))
print("只在", b, ":", sorted(db - da))
print("数量:", len(da), len(db))
