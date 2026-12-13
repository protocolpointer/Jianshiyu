# -*- coding: utf-8 -*-
"""检查数据库版本、表结构与数据完整性。"""
import sqlite3
import sys

conn = sqlite3.connect(sys.argv[1])
cur = conn.cursor()

print("user_version:", list(cur.execute("pragma user_version"))[0][0])
for table in ("daily_log", "goal", "profile"):
    cols = [r[1] for r in cur.execute(f"pragma table_info({table})")]
    print(f"{table} 列 ({len(cols)}):", ", ".join(cols))

print("\n数据检查")
print("  天数:", list(cur.execute("select count(*) from daily_log"))[0][0])
print("  有体重的天数:", list(cur.execute("select count(*) from daily_log where weight_kg is not null"))[0][0])
print("  有热量的天数:", list(cur.execute(
    "select count(*) from daily_log where coalesce(breakfast_kcal,0)+coalesce(lunch_kcal,0)"
    "+coalesce(dinner_kcal,0)+coalesce(snack_kcal,0) > 0"))[0][0])
print("  有称重时间的天数:", list(cur.execute(
    "select count(*) from daily_log where weight_time is not null"))[0][0])
print("  有空日期的行:", list(cur.execute(
    "select count(*) from daily_log where coalesce(weight_kg,0)=0 and breakfast='' and lunch='' "
    "and dinner='' and snack='' and summary=''"))[0][0])
print("  体重越界的行:", list(cur.execute(
    "select count(*) from daily_log where weight_kg is not null and (weight_kg < 20 or weight_kg > 300)"))[0][0])
print("  日期格式异常:", list(cur.execute(
    "select count(*) from daily_log where date not like '____-__-__'"))[0][0])
conn.close()
