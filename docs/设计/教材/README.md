# 教材子领域

人教版英语课本的内容维护与学生朗读练习：课本按年级+册次组织，课文归属单元，示范音频按句定位，学生逐句跟读评分并沉淀个人朗读记录。

## 功能地图

| 功能 | 权威设计 | 说明 | 代码入口 |
|---|---|---|---|
| 朗读课本 | [朗读课本.md](朗读课本.md) | 课本/课文/示范音频管理；学生按年级册次浏览、逐句跟读评分、查看个人朗读记录（2026-12-10 交付） | `backend/serva-core/.../core/{textbook,lesson,audio,speech,reading}`；`backend/serva-web-app/.../webapp/{textbook,lesson,speech,reading}`；`app/src/app/{textbooks,lessons,records,admin}`；`app/src/api/{textbooks,lessons,speech,records,admin}` |