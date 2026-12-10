# spike/data — 本地素材与标注

Phase 1 spike（语音评测）需要真实学生录音。raw 素材与真实标注**不进 Git**。

## 一、放哪里

```text
spike/data/
├── raw/                    ← 视频/音频原文件放这里（不入 Git）
├── audio/                  ← 脚本抽出的 16k WAV（自动生成，不入 Git）
├── annotate.csv            ← 你填的标注表（不入 Git）
└── annotate-template.csv   ← 标注模板（tracked）
```

## 二、raw/ 放什么、怎么命名

- 10–20 条（先给 3–5 条也可以）学生朗读/背诵视频或音频；
- 一条文件 = 一个学生读一段内容，建议 10–60 秒；
- 支持 `mp4/mov/m4v/m4a/mp3/wav`；微信视频保存原文件即可；
- 纯图片不能做语音评测，必须是能听到学生声音的文件；
- 命名：`stu01_20261129_01.mp4`
  - `stu01`：学生匿名编号（不要用姓名）
  - `20261129`：日期
  - `01`：当天第几条
- 不要带姓名、班级、学校；尽量用英文/数字文件名，避免脚本兼容问题。

## 三、annotate.csv 怎么填

复制模板：

```bash
cp spike/data/annotate-template.csv spike/data/annotate.csv
```

每条素材一行，示例：

```csv
id,audio,reference_text,eval_mode,score_coeff,error_words,acceptable_words,notes
stu01_20261129_01,audio/stu01_20261129_01.wav,"The leaves are green.",SENTENCE,1.5,leaves:MISREAD,are,第1条
```

| 列 | 说明 |
|---|---|
| `id` | 与视频文件名去扩展名一致 |
| `audio` | 固定写 `audio/<id>.wav`，脚本抽音频后自动对应 |
| `reference_text` | 学生应该读的单词/句子；含逗号时用双引号包住 |
| `eval_mode` | `WORD` / `SENTENCE` / `PARAGRAPH` |
| `score_coeff` | 腾讯儿童宽松度 1.0–4.0，越小越宽松；不确定写 1.5 |
| `error_words` | 已知错词，格式 `word:MISREAD\|word2:MISSING`；类型 `MISREAD/MISSING/EXTRA/PRONUNCIATION` |
| `acceptable_words` | 轻微不准但可接受的词，用 `\|` 分隔（用于算误杀率） |
| `notes` | 备注，可空 |

不知道错词时先把 `error_words` 留空，至少填 `reference_text`；可以先做定性对比，再补标注。

## 四、密钥放哪里

```bash
cp spike/speech-eval/.env.example spike/speech-eval/.env
```

填 `XFYUN_APP_ID`、`XFYUN_API_KEY`、`XFYUN_API_SECRET`、`TENCENT_SECRET_ID`、`TENCENT_SECRET_KEY`。
**不要把密钥发到聊天，也不要提交到 Git。**

## 五、微信视频怎么导出

1. 微信群里长按学生打卡视频 → 保存到相册；
2. iPhone 用 AirDrop、Android 用文件传输到 Mac；
3. 拖进 `spike/data/raw/`，按上面规则改名；
4. 多条可打包 zip 放同一目录，我来解压。

## 六、放好后

告诉我「数据放好了」，我会：

1. 用 ffmpeg（或 macOS 自带 `avconvert`）抽音频，统一 16k/16bit/单声道 WAV；
2. 生成 manifest；
3. 分别跑讯飞 ISE 与腾讯 SOE；
4. 把词级准确率、错词召回、儿童口音误报率、延迟、成本填进
   `docs/spike/语音评测选型报告.md`。

## 隐私与授权（必读）

- 素材必须**匿名**：不留姓名、班级、学校等可识别信息（文件名与内容都要）；
- 采集前必须取得**家长授权**，未授权素材一律不得使用；
- raw/audio/annotate.csv 只在本地，**不提交、不上传**；
- spike 结束后删除 raw 目录中的敏感素材。
