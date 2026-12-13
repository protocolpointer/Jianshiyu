# -*- coding: utf-8 -*-
"""
生成一份「演示用」数据库，用来截 README 的图。

刻意和真实数据完全不像：女性、168cm、71kg 起、目标 62kg，
日期从 11 月底开始，避免把使用者的真实体重和目标暴露出去。

用法：
    python scripts/seed_demo_profile.py <真实库副本> <演示库输出>
"""
import random
import sqlite3
import shutil
import sys
from datetime import date, timedelta

src, dst = sys.argv[1], sys.argv[2]
shutil.copyfile(src, dst)

random.seed(20261213)
conn = sqlite3.connect(dst)
cur = conn.cursor()

cur.execute("delete from daily_log")
cur.execute("delete from goal")
cur.execute("delete from profile")

# 演示人设：女、31 岁、168cm、用「斤」、中度活动
cur.execute(
    "insert into profile(id, height_cm, weight_unit, reminder_enabled, reminder_hour,"
    " reminder_minute, sex, age, activity_level) values(1, 168.0, 'JIN', 1, 20, 30,"
    " 'FEMALE', 31, 'MODERATE')"
)

today = date(2026, 12, 13)
start = today - timedelta(days=20)
cur.execute(
    "insert into goal(id, start_weight, goal_weight, start_date, target_date)"
    " values(1, 71.0, 62.0, ?, ?)",
    (start.isoformat(), (today + timedelta(days=90)).isoformat()),
)

MEALS = [
    ("两个鸡蛋、一杯豆浆", 380, "鸡肉饭，饭剩了三分之一", 620, "半碗杂粮饭、清炒青菜、一条鱼", 480, "", None),
    ("全麦面包两片、一杯牛奶", 320, "牛肉面，面没吃完", 560, "番茄鸡胸、凉拌黄瓜", 420, "一个苹果", 90),
    ("燕麦粥、水煮蛋", 300, "食堂三菜一汤，米饭半碗", 580, "清蒸鲈鱼、炒时蔬", 450, "", None),
    ("豆浆油条", 420, "盖浇饭", 700, "蔬菜汤、两个鸡翅", 380, "一杯无糖酸奶", 80),
    ("酸奶加麦片", 280, "鸡胸沙拉", 390, "杂粮饭、西兰花炒虾仁", 460, "", None),
]
SUMMARIES = [
    "今天没有吃夜宵，坚持住了",
    "中午饭局，饭只吃了半碗",
    "走路上下班，多走了三千步",
    "嘴馋想喝奶茶，忍住了，喝了杯水",
    "睡得有点晚，明天早点睡",
    "体重没掉也没涨，正常",
    "今天状态不错，晚上散步半小时",
]
TIMES = ["07:10", "07:25", "06:58", "07:40", "07:15"]

weight = 71.0
for i in range(21):
    day = start + timedelta(days=i)
    if day > today:
        break
    weight -= random.uniform(-0.15, 0.28)
    weight = round(max(68.4, weight), 2)
    text_b, kb, text_l, kl, text_d, kd, text_s, ks = MEALS[i % len(MEALS)]
    cur.execute(
        "insert into daily_log(date, weight_kg, breakfast, lunch, dinner, snack, summary,"
        " updated_at, breakfast_kcal, lunch_kcal, dinner_kcal, snack_kcal, activity_level,"
        " weight_time) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
        (
            day.isoformat(), weight, text_b, text_l, text_d, text_s,
            SUMMARIES[i % len(SUMMARIES)], 0, kb, kl, kd, ks,
            "MODERATE" if i >= 14 else None,
            TIMES[i % len(TIMES)],
        ),
    )

conn.commit()
print("演示数据天数:", list(cur.execute("select count(*) from daily_log"))[0][0])
print("目标:", list(cur.execute("select * from goal"))[0])
print("档案:", list(cur.execute("select height_cm, weight_unit, sex, age from profile"))[0])
print("最新体重:", list(cur.execute(
    "select date, weight_kg from daily_log order by date desc limit 1"))[0])
conn.close()
