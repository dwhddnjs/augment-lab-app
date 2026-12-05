# Android UI를 iOS 26 화면과 맞춤 15차 (영어 카드 설명 줄바꿈)

- 날짜: 2026-12-06
- 기기:
  - iPhone 17 Pro 시뮬레이터(iOS 26, 3x)
  - Android 에뮬레이터(API 36, `wm size 1206x2622` + `wm density 480` → 402×874dp, 3x)
- 결과: PASS
- 숫자: 영어 드래프트 3장(삐뽀삐뽀·간지럼 괴물·Flashy) 3x 캡처에서 잰 dp. "iOS ↔ Android" 순서.

## 원인

- Roboto는 글자 폭이 SF와 달라서, 같은 칸에서도 줄이 끊기는 자리가 달랐다.
- 영어 Flashy "Your Flash has 1 Ammo"는 iOS에서 칸에 들어가는데, Android에서만 0.2~2 넘쳐 "Ammo"가 내려갔다.
- 글자별 폭 보정, 칸 여유 0.8, "m"만 좁히기를 시도했지만 모두 안 됐다(13~14차).

## 바꾼 것

- **SF 폭 표**: macOS CoreText로 SF medium·bold의 글자 폭과 글자쌍 커닝을 9pt·7.5pt에서 쟀다.
  - 영어 카드 설명에 나오는 글자 76개와 글자쌍 775개를 숫자로만 담았다. 글꼴 파일·글리프는 넣지 않았다.
  - 생성기: `native/android/scripts/sf-card-metrics.sh`
- **줄 끊김 계산**: 이 표로 iOS(UILabel·CoreText)가 끊는 자리를 계산한다.
  - 앞에서부터 채운다. 낱말 사이, 낱말 속 하이픈 뒤, 슬래시 뒤에서만 끊는다.
  - 굵기가 바뀌는 자리는 커닝을 넣지 않는다.
- **Android 적용**: 계산한 자리에서 줄을 미리 끊는다.
  - 상자를 8dp 넓혀 Roboto가 다시 끊지 못하게 했다. 가운데 정렬이라 보이는 자리는 그대로다.
- **iOS 상자 폭**: iOS 카드 글자 상자는 3x 화소 경계에 맞춰져서 폭 103.68이 104.0이 된다. 계산에도 같은 반올림을 쓴다.
  - 이걸 빼면 간지럼 괴물 "deal 5-50 bonus magic"(SF 103.75)이 iOS와 달리 두 줄로 갈렸다.
- **적용 범위**:
  - 한국어는 지금 줄바꿈이 iOS와 같아 그대로 둔다.
  - 칸 줄 수보다 길어 말줄임이 붙는 설명도 그대로 둔다.
  - 표에 없는 글자가 있거나 한 덩이가 칸보다 넓으면 원래대로 Android가 끊는다.

## 확인

- **CoreText 정답지 비교**: macOS CoreText(CTFramesetter)가 영어 설명 321개를 8가지 폭(9pt 5개·7.5pt 3개)에서 끊은 자리와 2,568건 모두 같다.
  - 테스트: `IosCardLinesTest`
- **Mac SF와 iOS SF 폭 비교**: 세 카드 12줄의 잉크 폭이 iOS 캡처와 ±0.3 안이다(Mac 102.75 ↔ iOS 102.7 등).
- **영어 드래프트 3장, iOS ↔ Android 줄바꿈**:

| 카드 | 전 | 후 |
|---|---|---|
| Flashy | "Your Flash has 1 / Ammo and a 2 second / Cooldown." | "Your Flash has 1 Ammo / and a 2 second / Cooldown."(iOS와 같음) |
| 간지럼 괴물 6줄 | 같음 | 같음 |
| 삐뽀삐뽀 5줄 | 같음 | 같음 |

- Flashy 둘째 줄은 Roboto라 104.0으로, iOS 102.3보다 1.7 넓다. 끊는 자리는 같다.
- 커스텀 작은 카드(7.5pt)는 단위 테스트로만 확인했다.
- 단위 테스트 122개 통과.

## 남은 것

- **라이트 모드 챔피언 선택 검색 유리 굴절**: iOS 26 시스템 효과라 Android에 같은 기능이 없다. 흐림으로 대신한다.
