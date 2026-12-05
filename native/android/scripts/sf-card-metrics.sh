#!/bin/bash
# iOS 카드 글자 폭 표·줄바꿈 정답지를 다시 만든다(macOS). 증강 영어 데이터가 바뀌면 돌린다.
set -euo pipefail
root=$(git rev-parse --show-toplevel)
core=$root/native/ios/AugmentCore/Sources/AugmentCore
tmp=$(mktemp -d)
cp "$root/native/android/scripts/sf-card-metrics.swift" "$tmp/main.swift" # 여러 파일을 함께 빌드할 땐 맨 위 코드가 main.swift에만 허용된다
bin=$tmp/sf-card-metrics
swiftc -O -o "$bin" "$core/Text/RichText.swift" "$core/Data/RegexReplace.swift" "$tmp/main.swift"
"$bin" "$root"
