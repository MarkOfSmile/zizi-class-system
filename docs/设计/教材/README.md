# 教材

人教版英语课本的内容维护与学生朗读练习：课本按年级+册次组织，课文归属单元，示范音频按句定位，学生逐句跟读评分并沉淀个人朗读记录。

## 功能地图

| 功能 | 权威设计 | 说明 | 代码入口 |
|---|---|---|---|
| 朗读课本 | [朗读课本.md](朗读课本.md) | 课本/课文管理；示范音频直传登记与时间轴；学生按年级册次浏览、逐句跟读评分、查看个人朗读记录；课本文字与示范音频按版本缓存（2026-12-10 交付，2026-12-12 更新直传与端侧评测） | `backend/serva-core/.../core/{textbook,lesson,audio,speech,reading,resource}`；`backend/serva-web-app/.../webapp/{textbook,lesson,speech,reading,resource}`；`app/src/app/{textbooks,lessons,records,admin}`；`app/src/api/{textbooks,lessons,speech,records,admin,storage}`；`app/src/offline`；`app/src/media/speech` |
