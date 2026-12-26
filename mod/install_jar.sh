#!/bin/bash
# 退出游戏后执行：把 build/ 下新构建的 sfbridge jar 覆盖到 mods/，自动备份旧 jar。
set -e

PROJ="/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/sf-mod"
MODS="/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl/profiles/SkyFrontier-1.3.0/mods"
SRC_JAR="$PROJ/build/sfbridge-1.3.0-neoforge-1.21.1.jar"
DST_JAR="$MODS/sfbridge-1.3.0-neoforge-1.21.1.jar"
TS="$(date +%H%M%S)"

if pgrep -f "BootstrapLauncher" >/dev/null 2>&1; then
  echo "[拒绝] 游戏进程仍在运行，请先完全退出 Minecraft（含关闭窗口），再重新执行本脚本。"
  exit 1
fi

if [ -f "$DST_JAR" ]; then
  cp -p "$DST_JAR" "$MODS/sfbridge-old-$TS.jar.bak"
  echo "[备份] 旧 jar -> sfbridge-old-$TS.jar.bak"
fi

cp -p "$SRC_JAR" "$DST_JAR"
echo "[安装] 新 jar 已覆盖到 mods/"

python3 "$PROJ/tools/verify_install_jar.py" "$DST_JAR"
echo "完成。下次启动时本轮世界生成链/新成就/新 NBT 生效；世界生成结构需在新区块出现。"
