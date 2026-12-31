# 구름이의 숲속 일기 : 하루리듬 v2.1 UX 설계

## 디자인 원칙

- 앱 전체를 동등한 색깔 카드의 모음 대신 하나의 기억할 만한 장면(페르시안의 숲속 작은 책상)으로 통일한다. 캐릭터가 주체이고 UI는 종이 일기처럼 조용하다. 크림 종이, 세이지 잉크, 잔잔한 라일락, 작은 선 일러스트, 여백과 한국어의 명료한 위계. 과한 반짝임·그라데이션·의미 없는 장식을 피한다.
- 한 화면에서 먼저 할 일 하나를 분명하게. 손이 닿는 최소 48dp 터치 영역, 읽기 좋은 대비와 동적 글자 크기, 키보드는 메모를 선택했을 때만.
- 사용자 평가나 진단이 아닌 기록. 들뜸을 성취로 보상하거나 무기력·기록 누락을 구름이의 고통으로 돌리지 않는다. 기록 연속 일수, 벌점, 리셋 효과 없음. 건너뛰어도 언제든 돌아올 수 있다.
- Android 알림은 OS의 보통 알림으로만 제공한다. 기분·복약 기록을 개인정보로 취급하며 잠금을 강제로 해제하거나 다른 앱 위에 자동으로 강제 표시하지 않는다.

## 캐릭터 구현 개편

- 사진풍 일러스트를 폐기하고 독자적인 2D 카툰 캐릭터·배경을 Native Canvas로 구성한다. 눈·몸통·꼬리·앞발과 소품의 시간 기반 반복 동작, 탭 시 인사하는 상태 전환, 낮과 밤의 다른 색을 구현한다. 모션 감소 설정과 화면 생명주기를 존중한다.
- [고양이와 스프 개발자 Unity Korea 인터뷰](https://www.youtube.com/watch?v=LIG_J_RXQcM)에서 Unity 셰이더를 활용한 카툰 렌더링을 확인했다. 실제 리깅 기술이나 Spine 사용 여부는 확인되지 않는다. 우리 앱은 [Unity 2D 캐릭터 애니메이션 원리](https://learn.unity.com/article/how-to-animate-2d-characters)를 참고하되 게임 에셋을 추출·복제하지 않고 [Android Canvas](https://developer.android.com/reference/android/graphics/Canvas)로 독자 구현한다.

## 참고 자료와 적용

| 참고 자료 | 적용한 점 |
|---|---|
| [Apple Design Awards 2024](https://developer.apple.com/kr/design/awards/2024/) · [Bears Gratitude 제작자 이야기](https://developer.apple.com/news/?id=i74v3f4r) | 일기 기록을 친근한 동반자로 느끼게 하되 이용자 부담은 낮춘다. |
| [Gentler Streak](https://gentler.app/) | 이용자의 상태에 따라 필요하면 쉬어도 괜찮다는 원칙. |
| [SumOne](https://www.sumone.co/ko/) | 일정한 하루의 질문과 지속적으로 정이 드는 고유 캐릭터. |
| [Tiimo](https://www.tiimoapp.com/ko/product) · [Apple 2025 App Store Awards](https://www.apple.com/kr/newsroom/2025/12/apple-unveils-the-winners-of-the-2025-app-store-awards/) | 단계적 선택, 가시적인 진행, 반복 행동의 인지 부담 완화. |
| [Android 알림](https://developer.android.com/develop/ui/compose/notifications/create-notification) · [알람](https://developer.android.com/develop/background-work/services/alarms) | OS가 지원하는 액션, 잠금 화면 보호, 정확한 시각을 위한 선택 권한. |
| [PolarUs 사용자 경험 연구](https://journals.plos.org/digitalhealth/article?id=10.1371/journal.pdig.0001017) | 짧고 지속 가능한 자기기록을 지향. 자기기록 데이터가 의학적 진단을 대신하지 않도록 구분. |
| [frontend-design 스킬](https://github.com/anthropics/skills/blob/main/skills/frontend-design/SKILL.md) · [Impeccable native audit](https://github.com/pbakaus/impeccable/blob/main/.agents/skills/impeccable/reference/audit.native.md) | 공개 지침을 읽고 모바일 네이티브 화면에 적용: 한 가지 예술 방향, 일관된 간격, 색·타이포그래피·상호작용의 의도, 과도한 카드·아이콘 제거. |

레퍼런스는 구조와 경험의 영감으로만 사용했고 캐릭터와 그래픽은 원본이다. 어떤 레퍼런스와도 제휴하지 않는다.

## 합성 사용자 여정

| 상황 | 기대 흐름 | 실패 방지 |
|---|---|---|
| 아침 출근길, 복약은 했지만 기록은 안 함 | 알림 > 복용 기록 (현재 시), 혹은 시간 선택 > 시각 | 자동 기록 금지, 날짜 넘어간 알림과 중복·수정된 일정 검증 |
| 에너지가 낮은 점심 | 알림 > 3개 답 중 필요한 것만 톡 > 저장 | 키보드 없음, 이전·닫기·건너뛰기, 입력하지 않은 값은 미기록 |
| 높은 에너지, 낮은 즐거움 | 두 값을 독립적으로 기록 | 긍정적인 기분이나 성과라고 단정하지 않기 |
| 며칠간 기록을 쉬고 복귀 | 숲속 책상의 오늘 기록과 달력 | 잔소리·밀린 숙제·벌점 없음 |
| 밤이 지나 수면 기록 수정 | 실제 수면 선택, 취침·기상 상세 시간 수정 | 실제 수면과 침대에 있던 시간 구분, 기존 값 임의 덮어쓰기 방지 |
| 진료 전 기록 정리 | 기간 선택 > 추세와 기록 수 > 선택적 메모 포함 PDF | 미기록과 0/미복용을 분리, 외부 공유 전 명시적 선택 |

이는 설계를 점검하는 가상 사용자 여정이며 실제 환자 대상 실증 연구, 임상 검증 또는 S23 실기기 테스트를 뜻하지 않는다.

## v2.1 시각 감사에서 바꾼 점

- 사진 액자/장식용 태그/둥근 카드 모음 대신 캔버스의 숲속 장면과 일기장이라는 하나의 세계로 통일한다.
- Gaegu 오픈 라이선스 손글씨 디스플레이는 짧은 구름이의 대사·표제에만 적용한다. 일반 글자와 숫자·의료 정보는 네이티브 본문 폰트를 유지한다.
- 마음 팝업의 중복 단계 탭과 레이블을 제거해 질문 자체와 1/3 진행, 다섯 선택지를 바로 보게 한다. 확인 모달 추가 없이 세 번 선택으로 저장하는 흐름은 보존한다.
- 캐릭터는 장식용 이미지가 아니라 시간에 따라 움직이는 원본 2D 리그다. 모션 정지 설정, 접근성, 화면 벗어남을 반영한다. 사용자 자기 기록이나 점수에 따라 캐릭터를 벌주지 않는다.
