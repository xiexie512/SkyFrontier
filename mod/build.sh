#!/bin/bash
# 苍穹边境桥接模组离线构建脚本（macOS / NeoForge 1.21.1 / JDK21）
set -e

PROJ="/Users/burkerly.xie/Doubao/chats/2026-12-19/new-chat-7/sf-mod"
BASE="/Users/burkerly.xie/Library/Application Support/red.ghs.axolotl"
JH="$BASE/meta/java_versions/mojang-java-runtime-delta-mac-os-arm64-78b4178415da/jre.bundle/Contents/Home"
NF="$BASE/meta/libraries/net/neoforged/neoforge/21.1.251"
INSTANCE="$BASE/profiles/SkyFrontier-1.3.0"
SRC_DATA="$INSTANCE/datapacks/shy-frontier-data/data"
MODS="$INSTANCE/mods"
JAR_NAME="sfbridge-1.3.0-neoforge-1.21.1.jar"

rm -rf "$PROJ/out" "$PROJ/build"
mkdir -p "$PROJ/out" "$PROJ/build/sfbridge"

# 拼装 classpath：NeoForge client/universal + 1.21.1 official client + 本地依赖库 + 已装模组 API
# 注意：libraries 下混有 1.20.1 / 1.21.11 / Forge 跨版本 jar，必须排除，否则 javac 会命中
# 高版本泛型签名（如 3 参 MobRenderer）导致 "wrong number of type arguments; required 3"。
MC_OFF="$BASE/meta/libraries/net/minecraft/client/1.21.1/client-1.21.1-official.jar"
CP="$NF/neoforge-21.1.251-client.jar:$NF/neoforge-21.1.251-universal.jar:$MC_OFF"

# 本地 libs/：Sable（物理 API）、Create Aeronautics（航空学 API）的公开接口 jar。
# 这两个模组本身没装进实例，但编译自制方块接入代码时必须能看见它们的接口。
# 注意：NeoForge 客户端 jar 里 BlockEntityType$BlockEntitySupplier 已被补丁为 public，
# 所以 BlockEntityType.Builder 能正常编译；换成纯原版 jar 会报 private access。
if [ -d "$PROJ/libs" ]; then
  for j in "$PROJ/libs"/*.jar "$PROJ/libs/aero-inner"/*.jar "$PROJ/libs/create-inner"/*.jar; do
    [ -f "$j" ] && CP="$CP:$j"
  done
fi
# Create 本体：航空学桨叶继承 DirectionalKineticBlock，编译期必须看得见。
for j in "$INSTANCE/mods"/create-*.jar; do
  [ -f "$j" ] && CP="$CP:$j"
done
while IFS= read -r j; do
  case "$j" in
    *1.20.1*|*1.21.11*|*client-1.21.1-srg*|*forge/1.21.1-52*|*fmlloader/1.21.1*|*mclanguage/1.21.1*|*forge-1.20.1*|*forge-1.21.11*) continue ;;
  esac
  CP="$CP:$j"
done < <(find "$BASE/meta/libraries" -name "*.jar")
while IFS= read -r j; do CP="$CP:$j"; done < <(find "$INSTANCE/mods" -maxdepth 1 \( -iname "terrablender*.jar" -o -iname "geckolib*.jar" -o -iname "player-animation*.jar" \))

echo "[1/4] 编译 Java 源码..."
"$JH/bin/javac" -proc:none -encoding UTF-8 --release 21 -cp "$CP" \
  -d "$PROJ/out" $(find "$PROJ/src" -name "*.java")

echo "[2/4] 组装 staging..."
# 编译产物 class
cp -R "$PROJ/out/." "$PROJ/build/sfbridge/"
# 元数据
mkdir -p "$PROJ/build/sfbridge/META-INF"
cp "$PROJ/src/META-INF/neoforge.mods.toml" "$PROJ/build/sfbridge/META-INF/neoforge.mods.toml"
cp "$PROJ/src/META-INF/MANIFEST.MF" "$PROJ/build/sfbridge/META-INF/MANIFEST.MF"
# 内置数据包 data/ 全量（sf 主线 + 他人命名空间掉落表覆盖）
mkdir -p "$PROJ/build/sfbridge/data"
cp -R "$SRC_DATA/." "$PROJ/build/sfbridge/data/"
# 内置 sfbridge 资源（物品模型/语言），与外部资源包双保险
mkdir -p "$PROJ/build/sfbridge/assets"
cp -R "$INSTANCE/resourcepacks/shy-frontier-assets/assets/sfbridge" "$PROJ/build/sfbridge/assets/"

echo "[3/4] 打包 jar..."
( cd "$PROJ/build/sfbridge" && "$JH/bin/jar" --create --file "$PROJ/build/$JAR_NAME" . )

echo "[4/4] 校验 jar 内容..."
"$JH/bin/jar" --list --file "$PROJ/build/$JAR_NAME" | grep -E "mods.toml|SFBridge.class|data/sf/justquests/categories|data/sf/worldgen/structure/ancient_ruin" | head

echo "构建完成: $PROJ/build/$JAR_NAME"
