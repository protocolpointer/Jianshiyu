# -*- coding: utf-8 -*-
"""核对某天的摄入、体重，并按当前档案算一遍预期缺口。"""
import sqlite3
import sys

db, date = sys.argv[1], sys.argv[2]
conn = sqlite3.connect(db)
cur = conn.cursor()

print("profile:", list(cur.execute(
    "select height_cm, sex, age, activity_level, weight_unit from profile")))

row = list(cur.execute(
    "select weight_kg, breakfast_kcal, lunch_kcal, dinner_kcal, snack_kcal, "
    "breakfast, lunch, dinner, summary from daily_log where date=?", (date,)))
print("row:", row)

if row:
    w, bk, lk, dk, sk = row[0][:5]
    intake = sum(v or 0 for v in (bk, lk, dk, sk))
    print("weight:", w, "intake:", intake)
    h, sex, age, level, _ = list(cur.execute(
        "select height_cm, sex, age, activity_level from profile"))[0]
    if w and h and age and sex:
        bmr = 10 * w + 6.25 * h - 5 * age + (5 if sex == "MALE" else -161)
        factors = {"SEDENTARY": 1.2, "LIGHT": 1.375, "MODERATE": 1.55,
                   "HIGH": 1.725, "EXTREME": 1.9}
        tdee = round(bmr * factors.get(level, 1.2))
        print(f"bmr={round(bmr)} level={level} tdee={tdee} deficit={tdee - intake}")
conn.close()
