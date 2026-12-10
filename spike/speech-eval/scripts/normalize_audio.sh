#!/usr/bin/env bash
# 把音频转换为 16kHz/16bit/单声道 WAV，输出到 spike/data/audio/<basename>.wav
# 优先 ffmpeg；没有 ffmpeg 时用 macOS 自带 afconvert（必要时 avconvert）兜底。
# 用法: normalize_audio.sh <input-audio> [more-inputs...]
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
OUT_DIR="$REPO_ROOT/spike/data/audio"
mkdir -p "$OUT_DIR"

if [ "$#" -lt 1 ]; then
  echo "用法: $0 <input-audio> [more-inputs...]"
  exit 1
fi

have_ffmpeg=0
command -v ffmpeg >/dev/null 2>&1 && have_ffmpeg=1

have_afconvert=0
command -v afconvert >/dev/null 2>&1 && have_afconvert=1

have_avconvert=0
command -v avconvert >/dev/null 2>&1 && have_avconvert=1

if [ "$have_ffmpeg" -eq 0 ] && [ "$have_afconvert" -eq 0 ] && [ "$have_avconvert" -eq 0 ]; then
  echo "错误: 未找到 ffmpeg，也没有 macOS 的 afconvert/avconvert。"
  echo "  macOS:   brew install ffmpeg"
  echo "  Ubuntu:  sudo apt-get install ffmpeg"
  exit 1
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
      -ar 16000 -ac 1 -sample_fmt s16 \
      "$out"
  elif [ "$have_afconvert" -eq 1 ] && afconvert -f WAVE -d LEI16@16000 -c 1 "$input" "$out" 2>/dev/null; then
    :
  elif [ "$have_avconvert" -eq 1 ] && [ "$have_afconvert" -eq 1 ]; then
    tmp_dir="$(mktemp -d)"
    tmp_m4a="$tmp_dir/audio.m4a"
    if ! avconvert --source "$input" --output "$tmp_m4a" --preset PresetAppleM4A; then
      rm -rf "$tmp_dir"
      echo "失败: avconvert 无法处理 $input"
      continue
    fi
    afconvert -f WAVE -d LEI16@16000 -c 1 "$tmp_m4a" "$out"
    rm -rf "$tmp_dir"
  else
    echo "失败: 没有可用的音频转换工具处理 $input"
    continue
  fi
  echo "OK: $out"
done
