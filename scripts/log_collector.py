#!/usr/bin/env python3
"""Собирает четыре файла логов сервисов в один общий all.log.

Запускается отдельным контейнером log-collector. При старте пересобирает
all.log из уже существующих файлов (чтобы не было дублей после перезапуска),
затем дописывает новые строки по мере их появления.
"""
from __future__ import annotations

import os
import time
from pathlib import Path
from typing import BinaryIO

LOG_DIR = Path(os.getenv("LOG_DIR", "/logs"))
ALL_LOG = LOG_DIR / os.getenv("ALL_LOG_FILE", "all.log")
SOURCE_NAMES = [
    name.strip()
    for name in os.getenv("LOG_SOURCES", "backend.log,bot.log,frontend.log,database.log").split(",")
    if name.strip()
]


def write_lines(target: BinaryIO, source: str, text: str) -> None:
    for line in text.splitlines():
        target.write(f"[{source}] {line}\n".encode("utf-8"))


def rebuild_all_log() -> dict[str, int]:
    """Пересобирает all.log из текущих файлов и возвращает размеры-смещения."""
    offsets: dict[str, int] = {}
    tmp = ALL_LOG.with_name(ALL_LOG.name + ".tmp")
    with tmp.open("wb") as out:
        for name in SOURCE_NAMES:
            path = LOG_DIR / name
            if not path.exists():
                offsets[name] = 0
                continue
            with path.open("rb") as src:
                data = src.read()
            offsets[name] = len(data)
            write_lines(out, name, data.decode("utf-8", errors="replace"))
    tmp.replace(ALL_LOG)
    return offsets


def main() -> None:
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    offsets = rebuild_all_log()
    buffers: dict[str, str] = {name: "" for name in SOURCE_NAMES}

    with ALL_LOG.open("ab") as out:
        while True:
            for name in SOURCE_NAMES:
                path = LOG_DIR / name
                if not path.exists():
                    continue
                try:
                    size = path.stat().st_size
                except OSError:
                    continue
                if size < offsets.get(name, 0):
                    # Файл пересоздали/обрезали — читаем с начала.
                    offsets[name] = 0
                    buffers[name] = ""
                if size == offsets.get(name, 0):
                    continue
                try:
                    with path.open("rb") as src:
                        src.seek(offsets.get(name, 0))
                        chunk = src.read()
                        offsets[name] = src.tell()
                except OSError:
                    continue
                buffers[name] += chunk.decode("utf-8", errors="replace")
                while "\n" in buffers[name]:
                    line, buffers[name] = buffers[name].split("\n", 1)
                    out.write(f"[{name}] {line}\n".encode("utf-8"))
                out.flush()
            time.sleep(0.5)


if __name__ == "__main__":
    main()
