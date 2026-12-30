<img src="docs/icon.webp" width="112" align="right" alt="퇴근열차 아이콘">

# 퇴근열차 — 방치형 게임

일하는 동안에도 물 위를 달리는 밤 열차를 키우는 방치형 게임입니다. 하루에 몇 번, 30초씩 열어 칸을 고치고 이어 붙입니다.

**[소개 페이지](https://jeiel85.github.io/toegeun/)** · [개인정보처리방침](https://jeiel85.github.io/toegeun/privacy.html)

| 영어 이름 | 장르 | 기기 | 기술 | 상태 |
|---|---|---|---|---|
| Night Commute Train | 방치형 게임 | Android 8.0 이상 | Kotlin · libGDX | Google Play 비공개 테스트 제출 |

- 패키지: `com.jeiel85.toegeun` (디버그는 `.debug`). 출시 준비 상태는 [docs/PLAY_RELEASE.md](docs/PLAY_RELEASE.md)에 있습니다.
- GitHub에는 소스만 있고 APK는 내지 않습니다. 코드와 그림의 권리는 모두 보유합니다([LICENSE](LICENSE)).

![화면](docs/shots/preview.jpg)

## 놀이

- 열차는 혼자 달리며 운임을 법니다. 앱을 꺼 두어도 8시간(공방에서 늘릴 수 있음)까지 쌓입니다.
- **칸** 12종. 개조할수록 더 벌고 10·25·50·100…단계마다 두 배가 됩니다.
- **자리**가 이 게임에서 생각할 단 한 가지입니다. 칸마다 좋아하는 자리가 있고, 앞뒤로 옮겨 자리 배수를 올립니다.
- **역**에 닿을 때마다 동물 직장인 셋 가운데 하나를 태웁니다. 열 번째 역이 종점이고, 도장을 받아 다음 노선으로 떠납니다.
- **공방**에서 도장으로 노선이 바뀌어도 남는 것 8가지를 고칩니다.
- **급행**을 30분·4시간·9시간 보내 두면 **유실물**을 싣고 돌아옵니다. 24가지, 선반 여섯.
- **기적**(20초 동안 세 배)과 **별똥별**(누르면 운임)은 보고 있을 때의 재미입니다.
- **업무 화면**은 같은 게임을 예산표처럼 보여 줍니다. 표 안에서 그대로 놀 수 있습니다.
- 하늘은 휴대전화의 실제 시각을 따라 새벽·낮·노을·밤으로 바뀌고, 풍경은 두 역마다 여섯 곳으로 바뀝니다.

## 파는 것

| 상품 | 주는 것 |
|---|---|
| `remove_ads` | 광고로 받던 것을 광고 없이 바로 |
| `starter_pack` | 별 300개, 한밤 색 열차 (한 번만) |
| `stars_100` `stars_550` `stars_1500` | 별 |

저절로 뜨는 광고는 없습니다. 광고는 사용자가 고를 때만 나옵니다(하루 10번). 돈을 내고 뽑는 무작위 요소는 없습니다.

## 구조

규칙과 화면을 나눈 두 층입니다. 처음에는 MVC를 생각했지만, 화면을 매 장면 새로 그리는 게임이라 화면마다 컨트롤러를 두면 껍데기만 늘어납니다. 그래서 규칙(`Railway`)은 시각과 화면을 모르는 순수한 상태로 두고, 화면은 그 상태를 읽어 그리기만 하며, 사용자의 행동은 `Game` 한 곳을 거쳐 규칙에 전해집니다. 덕분에 규칙을 화면 없이 시험하고, 봇이 네 주를 몇 초에 살아 볼 수 있습니다. 안드로이드에 관한 것은 `Host`·`Trade` 인터페이스 너머에 있어 같은 게임이 PC 창에서도 돕니다.

| 모듈 / 꾸러미 | 책임 |
| --- | --- |
| `game` `core/Railway.kt` | 균형 숫자(`Rules`)와 철도의 모든 상태, 할 수 있는 일, 저장 글 |
| `game` `core/Cars.kt`, `Folk.kt`, `Goals.kt`, `Numbers.kt` | 칸과 자리 규칙 / 승객·공방·풍경·유실물·급행 / 할 일 / 한국식 큰 수 |
| `game` `core/Bots.kt` | 바쁜 사람·직장인 봇으로 성장 속도 재기 |
| `game` `view/Game.kt` | 어느 화면이 떠 있는지, 손짓, 규칙에 시키는 일, 저장 시점 |
| `game` `view/Scene.kt` + `assets/shaders/water.frag` | 하늘·땅·물·열차와 그 안의 승객 |
| `game` `view/Hud.kt`, `Pages.kt`, `Desk.kt` | 달리는 동안의 단추들 / 위에 덮는 쪽들 / 업무 화면 |
| `game` `view/Ui.kt`, `Kit.kt`, `Ears.kt`, `Words.kt` | 단추와 종이 / 그림·글자·도형 / 소리와 음악 / 이름과 설명 |
| `app` | 안드로이드 껍데기, 알림(`Reminder`), 광고(`shop/Ads.kt`), 결제(`shop/Shop.kt`) |
| `desktop` | PC 창, 화면을 찍는 도구, 아무 데나 누르는 시험 |

저장(`railway` SharedPreferences)은 `save`(이름=값 줄들, `Railway.write`), `sound`·`music`·`feel`·`notice`·`thrift`입니다. 산 것을 넘겨준 표시는 `save`의 `given`과 `play`의 `settled`에 있습니다. 칸·승객·유실물 같은 목록은 끝에만 더합니다.

## 만들고 확인하기

```powershell
.\gradlew.bat :game:test
.\gradlew.bat :game:balance
.\gradlew.bat :desktop:play
.\gradlew.bat :app:assembleDebug
```

- 램이 모자란 PC에서는 `tools/quick.sh core|all|test`가 Gradle 없이 컴파일합니다.
- `tools/shots.sh night,choice,pages`: 창 없이 화면을 찍어 `build/shots/sheet.jpg`로 모읍니다.
- `monkey <seed> <분>`(desktop): 아무 단추나 누르며 놀다가 멈추거나 누를 것이 없어지면 오류로 끝납니다.
- `tools/play.py`: 기기나 에뮬레이터에서 처음부터 눌러 봅니다. GitHub Actions `check`가 돌립니다.
- 그림: `art/STYLE.md`가 기준, `art/prompts`가 주문서, `art/new`가 원본(이미지 생성 도구)입니다. `tools/art.py`가 오려 `assets/gfx`에 넣습니다.
- 소리: `tools/sound.py`가 전부 합성합니다.
- 글꼴: 함렛, 프리텐다드(SIL OFL 1.1, `assets/fonts/OFL-*.txt`).
