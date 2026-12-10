# speech-eval spike harness

Phase 1b：与厂商无关的语音评测 spike harness，已接入 mock、腾讯云 SOE、科大讯飞 ISE。
真实调用需要 `.env` 凭证；mock 不依赖任何密钥。

## 结构

```
src/main/java/cn/fish/cloud/classbuddy/spike/speech/
  model/      EvalMode, IssueType, EvalRequest, EvalResult, WordResult, PhoneResult,
              ManifestEntry, GroundTruthWord
  provider/   SpeechEvalProvider (SPI), ProviderFactory, MockProvider（确定性打分：错词40/OK词92/未标注85）,
              TencentProvider + TencentResultMapper（SOE SDK）, XfyunProvider + XfyunSigner + XfyunXmlParser（WebSocket）
  io/         ManifestReader (JSONL), CsvManifestReader (annotate-template.csv), CsvParser
  audio/      AudioNormalizer（校验 16kHz/16bit/单声道 PCM WAV）
  metrics/    MetricsCalculator（词对齐 LCS P/R/F1、错词检测 TP/FP/FN、OK 误报率、
              得分分离 AUC、延迟 p50/p95、成本估算）
  SpikeRunner 入口 + CLI；DotEnv（读 CWD 下 .env）
scripts/
  normalize_audio.sh  任意音频 -> 16k/16bit/mono WAV（需 ffmpeg）
  extract_audio.sh    mp4/mov/m4v/avi/mkv/webm 抽音频 + loudnorm（需 ffmpeg）
```

## 构建

```bash
mvn -f spike/speech-eval/pom.xml test       # 跑测试
mvn -f spike/speech-eval/pom.xml package    # 打出 target/speech-eval-spike.jar（shade 可执行）
```

## 运行

```bash
# mock（不需要密钥/音频）
java -jar spike/speech-eval/target/speech-eval-spike.jar \
  --manifest spike/data/manifest.example.jsonl \
  --provider mock \
  --out spike/out

# 真实厂商（从仓库根目录）
cp spike/speech-eval/.env.example spike/speech-eval/.env   # 填密钥
java -jar spike/speech-eval/target/speech-eval-spike.jar \
  --manifest spike/data/manifest.jsonl \
  --provider tencent \
  --env spike/speech-eval/.env \
  --out spike/out
# --provider xfyun 同理
```

参数：

| 参数 | 说明 | 默认 |
|---|---|---|
| `--manifest <path>` | `.jsonl` 或 `.csv`（annotate-template 格式），必填 | — |
| `--provider <name>` | `mock` / `tencent` / `xfyun` | mock |
| `--env <path>` | 环境变量文件，相对当前工作目录 | `.env` |
| `--out <dir>` | 输出目录 | `spike/out` |
| `--limit <n>` | 只跑前 n 条 | 不限制 |
| `--threshold <score>` | 错词检测分数阈值 | 60 |
| `--cost-per-call <amount>` | 单次调用成本（美元，成本=该值×1000） | 0.005 |

输出（`--out` 目录）：

- `results-<provider>.json` — EvalResult 数组（含词级结果与 rawResponse）
- `results-<provider>.csv` — 每条 clip 一行的汇总表
- `report-<provider>.md` — 汇总指标表 + 每条 clip 摘要

## manifest 格式

JSONL（`spike/data/manifest.example.jsonl`，`#` 注释，audio 相对路径相对 manifest 所在目录）：

```json
{"id":"example-01","audio":"audio/example-01.wav","referenceText":"hello world how are you","evalMode":"SENTENCE","scoreCoeff":1.0,"groundTruth":[{"word":"world","type":"MISREAD"}]}
```

CSV（`spike/data/annotate-template.csv`）：`error_words=word:MISREAD|word2:MISSING`，
`acceptable_words=word|word2`（转 OK）。`score_coeff` 缺省 1.0。

## 音频脚本

```bash
spike/speech-eval/scripts/normalize_audio.sh input.mp3        # -> spike/data/audio/input.wav
spike/speech-eval/scripts/extract_audio.sh raw/sample-01.mp4  # 抽音频 + loudnorm
```

优先使用 ffmpeg（带 loudnorm）；macOS 没有 ffmpeg 时自动用系统自带 `avconvert + afconvert` 兜底（不做 loudnorm）。两个脚本都不会自动安装 ffmpeg。

## 厂商限制与坑

### 腾讯 SOE
- SDK `tencentcloud-sdk-java-soe`，服务端 `soe.tencentcloudapi.com`，API 版本 2018-07-24。
- 16k/16bit/mono PCM；单词/句子 ≤60s，段落 ≤300s，文件 ≤64MB。
- Init `WorkMode=0`、`EvalMode` 0/1/2、`ScoreCoeff` 1.0–4.0（越小越适合儿童）；Transmit 末帧 `IsEnd=1`。
- `MatchTag` 0 匹配/1 新增/2 缺少/3 错读/4 未录入；`PronAccuracy=-1` 不能当 0 分。
- 后付费 0.005 元/次，免费并发 50。

### 讯飞 ISE
- WebSocket `wss://ise-api.xfyun.cn/v2/open-ise`；签名 host/date/request-line + HMAC-SHA256。
- 16k/16bit/mono；单帧 ≤19200B，会话 ≤5 分钟（建议 ≤3 分钟），默认并发 50。
- `category` read_word/read_sentence/read_chapter；`dp_message` 16 漏读/32 增读/64 回读/128 替换。
- `is_rejected=true` 或 `except_info` 非 0 时分数无效，按无效录音处理。
- 官方价格未公开，需商务书面报价。

## .env

Runner 用 `--env` 读取（默认 CWD 下 `.env`），key=value、`#` 注释，mock 不依赖。
模板见 `.env.example`；真实密钥不进 Git（`.gitignore` 已含 `.env`）。

## 结果回填

真实数据跑完后，把各 provider 的 `report-<provider>.md` 汇总指标抄到
`docs/spike/语音评测选型报告.md` 的结果对比表。
