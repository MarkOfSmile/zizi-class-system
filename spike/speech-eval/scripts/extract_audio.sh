#!/usr/bin/env bash
# 从视频 (mp4/mov/m4v/avi/mkv/webm) 抽取音频，转 16kHz/16bit/单声道 WAV，
# 输出到 spike/data/audio/<basename>.wav。
# 优先 ffmpeg（带 loudnorm）；没有 ffmpeg 时用 macOS 自带 avconvert + afconvert 兜底。
# 用法: extract_audio.sh <input-video> [more-inputs...]
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
OUT_DIR="$REPO_ROOT/spike/data/audio"
mkdir -p "$OUT_DIR"

if [ "$#" -lt 1 ]; then
  echo "用法: $0 <input-video> [more-inputs...]"
  exit 1
fi

have_ffmpeg=0
command -v ffmpeg >/dev/null 2>&1 && have_ffmpeg=1

have_apple=0
if command -v avconvert >/dev/null 2>&1 && command -v afconvert >/dev/null 2>&1; then
  have_apple=1
fi

if [ "$have_ffmpeg" -eq 0 ] && [ "$have_apple" -eq 0 ]; then
  echo "错误: 未找到 ffmpeg，也没有 macOS 的 avconvert/afconvert。"
  echo "  macOS:   brew install ffmpeg（或确认 /usr/bin/avconvert 可用）"
  echo "  Ubuntu:  sudo apt-get install ffmpeg"
  exit 1
fi

if [ "$have_ffmpeg" -eq 0 ]; then
  echo "提示: 未找到 ffmpeg，使用 macOS 原生 avconvert/afconvert 兜底（不做 loudnorm）。"
fi

for input in "$@"; do
  if [ ! -f "$input" ]; then
    echo "跳过（不存在）: $input"
    continue
  fi
  base="$(basename "$input")"
  base="${base%.*}"
  out="$OUT_DIR/$base.wav"

  if [ "$have_ffmpeg" -eq 1 ]; then
    ffmpeg -y -hide_banner -loglevel error -i "$input" \
      -vn \
      -ar 16000 -ac 1 -sample_fmt s16 \
      -af "loudnorm=I=-16:TP=-1.5:LRA=11" \
      "$out"
  else
    tmp_dir="$(mktemp -d)"
    tmp_m4a="$tmp_dir/audio.m4a"
    if ! avconvert --source "$input" --output "$tmp_m4a" --preset PresetAppleM4A; then
      rm -rf "$tmp_dir"
      echo "失败: avconvert 无法处理 $input"
      continue
    fi
    afconvert -f WAVE -d LEI16@16000 -c 1 "$tmp_m4a" "$out"
    rm -rf "$tmp_dir"
  fi
  echo "OK: $out"
done
