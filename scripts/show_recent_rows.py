# -*- coding: utf-8 -*-
"""打印最近几天的体重/时间/活动水平，用于对比备份与设备。"""
import sqlite3
import sys

for path in sys.argv[1:]:
    print("===", path)
    conn = sqlite3.connect(path)
    rows = list(conn.execute(
        "select date, weight_kg, weight_time, activity_level from daily_log "
        "where date >= '2026-12-08' order by date desc"))
    for r in rows:
        print("  ", r)
    conn.close()
