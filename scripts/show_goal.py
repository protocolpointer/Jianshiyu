# -*- coding: utf-8 -*-
"""打印 goal 表内容。"""
import sqlite3
import sys

conn = sqlite3.connect(sys.argv[1])
print("goal:", list(conn.execute("select * from goal")))
conn.close()
