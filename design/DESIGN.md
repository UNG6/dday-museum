---
name: D-day 박물관
description: 내가 고른 배경 위에 D-day를 띄우는 안드로이드 앱의 화면 규칙
colors:
  text-on-photo: "#FFFFFF"
  tab-text: "#F5F5F5"
  settings-icon: "#949494"
  glass-dark: "#00000047"
  glass-dark-hero: "#00000033"
  glass-light: "#FFFFFF9E"
  ink-dark: "#17171A"
  scrap-card: "#F0ECFA99"
  scrap-card-dark: "#2B28339E"
  scrap-ink: "#23202B"
  scrap-ink-dark: "#F1EFF8"
  scrap-accent: "#3D3480"
  scrap-accent-dark: "#B9ADFF"
  deco-ground: "#5E5E68"
  badge-youtube: "#E53935"
  badge-photo: "#FF8FC7"
  badge-video: "#A8D8FF"
  badge-gif: "#FFF176"
typography:
  big-number:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "64sp"
    fontWeight: 800
    lineHeight: 1.1
  section-title:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "20sp"
    fontWeight: 600
  body:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "18sp"
    fontWeight: 400
  body-small:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
  label:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
  badge:
    fontFamily: "Pretendard, sans-serif"
    fontSize: "12sp"
    fontWeight: 600
rounded:
  panel: "12dp"
  tab-bar: "20dp"
  pill: "999dp"
spacing:
  unit: "4dp"
  screen-side: "16dp"
  screen-top: "24dp"
  panel-y: "12dp"
  panel-x: "16dp"
  gap: "12dp"
  tab-bar-bottom: "16dp"
  list-row: "48dp"
  tab-icon: "26dp"
components:
  panel-glass:
    backgroundColor: "{colors.glass-dark}"
    textColor: "{colors.text-on-photo}"
    rounded: "{rounded.panel}"
    padding: "12dp 16dp"
  panel-hero:
    backgroundColor: "{colors.glass-dark-hero}"
    textColor: "{colors.text-on-photo}"
    typography: "{typography.big-number}"
    rounded: "{rounded.panel}"
  panel-scrap:
    backgroundColor: "{colors.scrap-card}"
    textColor: "{colors.scrap-ink}"
    rounded: "{rounded.panel}"
    padding: "12dp 16dp"
  panel-scrap-dark:
    backgroundColor: "{colors.scrap-card-dark}"
    textColor: "{colors.scrap-ink-dark}"
    rounded: "{rounded.panel}"
    padding: "12dp 16dp"
  tab-bar:
    backgroundColor: "{colors.glass-dark}"
    textColor: "{colors.tab-text}"
    typography: "{typography.body-small}"
    rounded: "{rounded.tab-bar}"
  list-row:
    textColor: "{colors.text-on-photo}"
    typography: "{typography.body}"
    height: "{spacing.list-row}"
  chip-selected:
    backgroundColor: "{colors.scrap-accent}"
    textColor: "{colors.scrap-card}"
    rounded: "{rounded.pill}"
---

<!-- 초안. 원본은 'D-day 박물관 화면 배치 에디터'와 계획서의 'UI 규격(확정)'. 에디터에서 바꾸면 이 파일도 다시 정리한다. -->

# Design System: D-day 박물관

## Overview

**Creative North Star: "나만의 전시실"**

이 앱은 내가 고른 것을 거는 작은 전시실이다. 배경 사진·영상은 벽에 건 작품이고, D-day와 목록은 그 옆에 붙인 작은 설명판이다. 설명판이 작품을 가리면 안 되므로 UI는 늘 한 발 물러서 있다.

배경 사진·GIF·영상이 화면의 주인공이고, UI는 그 위에 얹힌 반투명 칸이다. 어떤 배경 위에서도 거슬리지 않도록 장식·테두리·그림자를 빼고, 글씨 다섯 단계와 4dp 간격만으로 정리한다. 꾸밈(스티커·테두리)은 사용자가 넣을 때만 생긴다.

UI 스타일은 두 가지이고 설정에서 고른다. B(사진 위 큰 숫자)는 거의 투명한 유리 칸으로 사진이 가장 많이 보이고, C(스크랩 카드)는 연보라빛 반투명 카드로 칸이 또렷하다. 앱의 처음 스타일은 B이고, C는 설정에서 바꾼다. 각각 일반·다크 모드가 있어 모두 네 가지다. 배치와 내 색은 스타일과 따로 저장되어 스타일을 바꿔도 남는다.

**Key Characteristics:**
- 배경은 작품, UI는 옆에 붙인 설명판
- 글씨는 다섯 단계, 간격은 4dp 단위
- 윤곽선·그림자 없음
- 색은 글씨 1가지 + 강조 1가지

## Colors

사진 위의 흰 글씨와 반투명 칸이 기본이고, 강조색은 스타일마다 하나뿐이다.

### Primary
- **사진 위 흰 글씨** (#FFFFFF): 모든 칸의 글씨. 배경 위에서 읽혀야 하는 글씨는 전부 이 색이다.
- **스크랩 보라** (#3D3480, 다크 #B9ADFF): C 스타일의 강조색. 선택된 칩, 토글, 태그, 주 버튼, 막대, 오늘 날짜, 선택된 탭에 쓴다. 사용자가 '내 색'으로 바꿀 수 있다.

### Neutral
- **어두운 유리** (검정 28%, 대표 D-day는 20%): B 다크와 기본 칸 바탕.
- **밝은 유리** (흰색 62%): B 일반 모드 칸 바탕, 글씨는 #17171A.
- **스크랩 카드** (연보라 #F0ECFA 60%, 다크 #2B2833 62%): C 스타일 칸 바탕. 글씨는 #23202B, 다크는 #F1EFF8.
- **흐린 흰색** (#F5F5F5): 아래 탭 글씨. 대표 D-day가 더 눈에 띄게 한다.
- **설정 회색** (#949494, 60% 불투명): 홈 오른쪽 위 톱니바퀴.
- **꾸미기 바탕** (#5E5E68): 꾸미기 화면의 기본 배경. 검정보다 덜 부담스럽게.

### 종류 배지 (박물관·갤러리)
- **유튜브** (#E53935, 흰 글씨), **사진** (#FF8FC7), **영상** (#A8D8FF), **GIF** (#FFF176). X는 검정, 인스타는 분홍~주황 그라데이션.

**The One Accent Rule.** 강조색은 한 화면에 한 가지다. 종류 배지 색은 정보를 구분하는 표시라 강조색으로 쓰지 않는다.

## Typography

**글씨체:** Pretendard(기본). 설정에서 폰 글씨체 따라가기, 고운돋움, 나눔명조, 나눔손글씨 펜, 검은고딕, 내 글씨체 파일로 바꿀 수 있다.

### Hierarchy
- **큰 숫자** (아주 굵게 800, 64sp): 대표 D-day 숫자만.
- **칸 제목** (조금 굵게 600, 20sp): 달력 '12월' 같은 칸 머리.
- **본문** (보통 400, 18sp): 대표 D-day 제목줄('2028 수능까지'), D-day 목록 이름·값.
- **작은 본문** (보통 400, 16sp): 달력 날짜, 아래 탭 글씨, 대표 D-day 날짜줄.
- **라벨** (보통 400, 14sp, 85% 불투명): 요일 머리글, 작은 보조 글씨.
- **배지** (조금 굵게 600, 12sp, 예외): 색 딱지에만 쓴다. 썸네일 종류(YT·사진·영상·GIF·X·인스타), 길이·구간, '대표'·'달력 일정'·'사용 중', 파일 크기.

**The Five Steps Rule.** 칸 안의 글씨는 이 다섯 단계만 쓴다. 화면마다 크기를 새로 만들지 않는다. 예외는 둘뿐이다: 배지(12sp), 그리고 12달 보기·한 장 전체 달력처럼 한눈에 보는 미리보기 속 날짜.

## Layout

- 기준 화면 너비 약 384dp(갤럭시 기본 해상도).
- 간격은 4dp 단위. 화면 좌우 16dp, 칸 안쪽 위아래 12dp·좌우 16dp, 붙어 있는 칸 사이 12dp.
- 홈은 사용자가 에디터에서 정한 배치를 따른다(화면 높이 대비 설정 2%, 대표 D-day 12%, 아래 탭 31%, D-day 목록 50%, 이번 달 달력 69%). 아래 탭과 D-day 목록 사이는 사진이 보이는 빈 공간이다.
- 홈을 뺀 화면은 위 24dp부터 칸 사이 12dp로 자동으로 쌓고, 아래 탭은 바닥에서 16dp 위에 붙는다. 칸을 직접 옮기면 그 화면만 자동 맞춤이 꺼진다.
- 누르는 줄과 버튼은 높이 48dp 이상(안드로이드 권장 최소 터치 크기). D-day 목록 한 줄도 48dp.
- 긴 이름은 목록에서 한 줄로 줄이고 끝을 '…'로, 상세 화면에서는 전부 보여 준다. 대표 D-day 숫자와 D-day 값은 줄이지 않는다.

## Elevation & Depth

그림자 없음. 깊이는 칸 바탕의 투명도로만 나타낸다(대표 D-day 20%, 다른 칸 28%, 달력 화면 20%). 글씨 윤곽선도 넣지 않는다.

**The Glass Not Shadow Rule.** 칸을 띄워 보이고 싶으면 그림자 대신 투명도를 바꾼다.

## Shapes

- 칸 모서리 12dp, 아래 탭 20dp, 칩·버튼은 알약 모양.
- 테두리는 쓰지 않는다. 목록 줄 구분은 아주 옅은 선(흰색 14%)만.
- 박물관 썸네일은 16:9 틀 고정. 세로 작품은 가운데에 두고 양옆을 같은 그림의 흐린 확대본으로 채운다.

## Components

- **칸(패널):** 반투명 바탕 위 흰 글씨. 안쪽 여백 12dp·16dp, 모서리 12dp. 스타일에 따라 어두운 유리·밝은 유리·스크랩 카드.
- **대표 D-day:** 제목줄(본문) · 큰 숫자(64sp) · 날짜줄(작은 본문). 바탕은 20%로 다른 칸보다 옅다. 앱을 열거나 홈으로 돌아올 때 등장 모션이 한 번 나온다.
- **아래 탭:** D-day · 달력 · 박물관 · 갤러리. 아이콘 26dp(모래시계, 달력, 기둥 건물, 액자 사진)가 글씨 위에 4dp 간격으로. 글씨 #F5F5F5, 모서리 20dp. 선택된 탭은 굵게(C는 강조색).
- **D-day·박물관 카드:** 항목마다 떨어진 카드. 왼쪽 ≡ 손잡이로 순서를 바꾸고, 오른쪽 D-day 숫자는 같은 선에 맞춘다.
- **칩 줄:** 한 줄로만 두고 넘치면 옆으로 밀어서 본다(오른쪽 끝이 흐려짐). 정렬 버튼은 줄 오른쪽 끝에 따로. 선택된 칩은 강조색.
- **토글:** 켜면 강조색 바탕, 끄면 회색 35%.
- **위 막대:** 왼쪽에 홈 또는 뒤로 아이콘, 가운데·왼쪽에 제목(20sp), 오른쪽에 동작. 자주 쓰는 동작(추가·뒤로·홈)은 아이콘 하나만 둔다(예: 새 소식의 채널 추가도 '+' 아이콘 하나). 가끔 쓰는 동작은 글자로 둔다.
- **종류 배지:** 썸네일 왼쪽 위에 종류(YT, YT 쇼츠, 영상, 사진, GIF, X, 인스타), 오른쪽 아래에 구간·길이.
- **꾸미기 화면:** 위 막대(취소 · 꾸미기 · 저장, 가운데 정렬), 편집 중인 글씨는 1.8배로 크게, 아래 도구 시트(배경·글씨·모션·소리). 크기 막대는 동그란 손잡이를 잡으면 살짝 커진다.

## Do's and Don'ts

### Do:
- **Do** 모든 글씨를 다섯 단계(64·20·18·16·14sp) 안에서 고른다.
- **Do** 간격을 4dp 단위로 맞춘다(16·12·24dp).
- **Do** 칸 바탕은 반투명 단색으로 두고, 스타일(B·C)과 모드(일반·다크)에 따라 바꾼다.
- **Do** 누르는 것은 모두 48dp 이상으로 만든다.
- **Do** 날짜의 요일은 '금요일'처럼 다 쓴다.

### Don't:
- **Don't** 글씨에 윤곽선이나 그림자를 넣지 않는다(시험해 봤지만 보기 좋지 않아 뺐다).
- **Don't** 칸에 테두리·그림자·장식을 더하지 않는다.
- **Don't** 대표 D-day 숫자와 D-day 값을 '…'로 줄이지 않는다.
- **Don't** 강조색을 한 화면에 두 가지 이상 쓰지 않는다.
