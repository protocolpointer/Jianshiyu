# -*- coding: utf-8 -*-
"""
把数据库种子成已知状态，仅用于截取界面渲染结果。

用法：
    python seed_demo.py <db 路径> <单位 KG|JIN> <身高cm>

不会伪造记录内容，只设定身高、单位与一个目标，方便比对不同单位下的显示。
"""
import sqlite3
import sys

db_path, unit, height = sys.argv[1], sys.argv[2], float(sys.argv[3])

conn = sqlite3.connect(db_path)
cur = conn.cursor()

print("tables:", [r[0] for r in cur.execute(
    "select name from sqlite_master where type='table' order by name")])
print("daily:", list(cur.execute("select date, weight_kg from daily_log")))

cur.execute("delete from profile")
cur.execute(
    "insert into profile(id, height_cm, weight_unit) values(1, ?, ?)",
    (height, unit),
)

rows = list(cur.execute("select * from goal"))
if not rows:
    cur.execute(
        "insert into goal(id, start_weight, goal_weight, start_date, target_date) "
        "values(1, 78.3, 71.0, '2026-11-15', '2027-02-15')"
    )

conn.commit()
print("profile:", list(cur.execute("select * from profile")))
print("goal:", list(cur.execute("select * from goal")))
conn.close()
