#!/bin/bash
# tools/quick.sh core|all|test : compiles without Gradle (which wants more memory than this PC often has) into build/quick/. Run with: java -cp "$(cat build/quick/cp)" <main class>
cd "$(dirname "$0")/.." || exit 1; G=~/.gradle/caches/modules-2/files-2.1; V=2.2.10; mkdir -p build/quick
jar() { ls "$G/$1/$2/$3"/*/"$2-$3${4:+-$4}.jar" 2>/dev/null | head -1; }
win() { cygpath -m "$1"; }
join() { local s=""; for j in "$@"; do [ -n "$j" ] && s="$s$(win "$j");"; done; echo "$s"; }
K=org.jetbrains.kotlin; COMP=$(join "$(jar $K kotlin-compiler-embeddable $V)" "$(jar $K kotlin-stdlib $V)" "$(jar $K kotlin-script-runtime $V)" "$(jar $K kotlin-reflect 1.6.10)" "$(jar $K kotlin-daemon-embeddable $V)" "$(ls $G/org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm/1.8.0/*/*1.8.0.jar | head -1)" "$(ls $G/org.jetbrains/annotations/13.0/*/annotations-13.0.jar | head -1)")
D=com.badlogicgames.gdx; X=1.14.2; LIB=$(join "$(jar $K kotlin-stdlib $V)" "$(jar $D gdx $X)" "$(jar $D gdx-freetype $X)" "$(jar $D gdx-backend-lwjgl3 $X)" "$(jar $D gdx-platform $X natives-desktop)" "$(jar $D gdx-freetype-platform $X natives-desktop)" "$(ls $G/com.badlogicgames.gdx/gdx-jnigen-loader/*/*/*[0-9].jar | tail -1)" "$(ls $G/com.badlogicgames.jlayer/jlayer/*/*/*[0-9]-gdx.jar | tail -1)" "$(ls $G/org.jcraft/jorbis/*/*/*[0-9].jar | tail -1)" $(for m in $(ls $G/org.lwjgl); do v=$(ls $G/org.lwjgl/$m | sort -V | tail -1); ls $G/org.lwjgl/$m/$v/*/*.jar | grep -E "$v(-natives-windows)?\.jar$"; done) "$(ls $G/junit/junit/4.13.2/*/junit-4.13.2.jar | head -1)" "$(ls $G/org.hamcrest/hamcrest-core/1.3/*/hamcrest-core-1.3.jar | head -1)")
case $1 in tune) src="build/tune";; core) src="game/src/main/kotlin/com/jeiel85/toegeun/core";; test) src="game/src/main/kotlin game/src/test/kotlin";; *) src="game/src/main/kotlin desktop/src/main/kotlin";; esac
echo "$(win "$PWD/build/quick/out");$LIB" > build/quick/cp
java -Xmx640m -XX:+UseSerialGC -cp "$COMP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 -nowarn -d build/quick/out -cp "$LIB" $src 2>&1 | grep -v "^warning" ; exit ${PIPESTATUS[0]}
