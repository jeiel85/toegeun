#!/bin/bash
# tools/sign.sh : takes the unsigned bundle of the newest commit on main from GitHub (the check must have passed), signs it with the upload key of this computer, and proves both.
cd "$(dirname "$0")/.." || exit 1; set -e; P=.keystore/release-signing.properties; O=build/play; C=$(git log -1 --format=%H -- . ':!docs/*.md'); [ -f $P ]
[ -z "$(git status --porcelain)" ] || { echo "there are changes that are not committed"; exit 1; }
R=$(gh run list -w check -c "$C" -L 1 --json databaseId,conclusion --jq '.[]|select(.conclusion=="success")|.databaseId'); [ -n "$R" ] || { echo "no passed check for $C"; exit 1; }
rm -rf $O; mkdir -p $O; gh run download "$R" -n bundle -D $O
get() { sed -n "s/^$1=//p" $P | tr -d '\r'; }; export KP; KP=$(get storePassword); K=.keystore/$(get keystorePath); A=$(get keyAlias)
jarsigner -keystore "$K" -storepass:env KP -keypass:env KP -digestalg SHA-256 -sigalg SHA256withRSA $O/app-release.aab "$A" > /dev/null
jarsigner -verify $O/app-release.aab | grep -E "jar verified|검증" ; echo "bundle: $(keytool -printcert -jarfile $O/app-release.aab | grep -o 'SHA256: .*')"; echo "key:    $(keytool -list -v -keystore "$K" -storepass:env KP | grep -o 'SHA256: .*')"; ls -l $O/app-release.aab; sha256sum $O/app-release.aab
