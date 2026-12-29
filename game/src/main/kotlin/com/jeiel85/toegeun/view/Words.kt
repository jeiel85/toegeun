package com.jeiel85.toegeun.view

import com.jeiel85.toegeun.core.Car
import com.jeiel85.toegeun.core.Craft
import com.jeiel85.toegeun.core.Express
import com.jeiel85.toegeun.core.Folk
import com.jeiel85.toegeun.core.Goal
import com.jeiel85.toegeun.core.Land
import com.jeiel85.toegeun.core.whole
import java.util.Locale

/** What things are called and what they do, as the player reads it. */
object Words {
    fun name(c: Car) = when (c) {
        Car.COMMUTE -> "통근칸"; Car.SNACK -> "분식칸"; Car.LIBRARY -> "책방칸"; Car.ARCADE -> "오락실칸"; Car.MAIL -> "우편칸"; Car.BATH -> "목욕탕칸"
        Car.SLEEP -> "침대칸"; Car.GARDEN -> "온실칸"; Car.KARAOKE -> "노래방칸"; Car.CATS -> "고양이칸"; Car.DINER -> "식당칸"; Car.STAR -> "별보기칸"
    }
    /** The rule of its place, short enough for one line. */
    fun rule(c: Car) = when (c) {
        Car.COMMUTE -> "뒤에 달린 칸마다 +12%"; Car.SNACK -> "양옆 칸을 +40%"; Car.LIBRARY -> "시끄러운 칸이 옆에 없으면 ×2"; Car.ARCADE -> "시끄러운 옆 칸마다 +80%"
        Car.MAIL -> "맨 앞이나 맨 뒤면 ×2.5"; Car.BATH -> "침대칸 옆이면 ×2.5"; Car.SLEEP -> "맨 뒤 세 칸 안이면 ×2.2, 시끄러우면 절반"; Car.GARDEN -> "분식칸·식당칸 옆이면 ×2.2"
        Car.KARAOKE -> "조용한 칸이 옆에 없으면 ×2.5"; Car.CATS -> "뒤에 달린 칸 모두 +8%"; Car.DINER -> "양옆 칸 +25%, 온실칸 옆이면 ×2"; Car.STAR -> "맨 뒤면 ×3"
    }
    fun name(f: Folk) = when (f) {
        Folk.BEAR -> "곰 부장"; Folk.CAT -> "고양이 인턴"; Folk.TURTLE -> "거북이 대리"; Folk.RABBIT -> "토끼 과장"; Folk.OWL -> "올빼미 개발자"; Folk.ROOSTER -> "수탉 팀장"; Folk.PENGUIN -> "펭귄 영업"; Folk.FOX -> "여우 경리"
        Folk.SLOTH -> "나무늘보 사원"; Folk.DOG -> "시바 신입"; Folk.RACCOON -> "너구리 총무"; Folk.DEER -> "사슴 디자이너"; Folk.HIPPO -> "하마 사장"; Folk.MOLE -> "두더지 야근러"; Folk.PARROT -> "앵무새 상담원"; Folk.OTTER -> "수달 홍보"
    }
    fun effect(f: Folk) = when (f) {
        Folk.BEAR -> "맨 앞 칸 수입 +100%"; Folk.CAT -> "눌러서 받는 운임 +200%"; Folk.TURTLE -> "자리를 비운 동안 수입 +30%"; Folk.RABBIT -> "열차 속도 +20%"
        Folk.OWL -> "저녁 7시~아침 7시 수입 +50%"; Folk.ROOSTER -> "아침 7시~저녁 7시 수입 +35%"; Folk.PENGUIN -> "통근칸·우편칸 +100%"; Folk.FOX -> "모든 비용 8% 할인"
        Folk.SLOTH -> "침대칸·목욕탕칸 +100%"; Folk.DOG -> "기적이 5초 더 오래"; Folk.RACCOON -> "급행이 20% 빨리 돌아옴"; Folk.DEER -> "책방·온실·별보기칸 +100%"
        Folk.HIPPO -> "맨 뒤 칸 수입 +100%"; Folk.MOLE -> "모든 수입 +20%"; Folk.PARROT -> "시끄러운 칸 +60%"; Folk.OTTER -> "조용한 칸 +25%"
    }
    /** What each of them mutters now and then on the way home. */
    fun mutter(f: Folk) = when (f) {
        Folk.BEAR -> listOf("회식은… 다음 주로", "내일 회의 몇 시였지"); Folk.CAT -> listOf("커피 석 잔째", "제 이름은 저기요가 아닌데"); Folk.TURTLE -> listOf("지각 아니고 유연근무", "천천히 가도 도착은 하더군"); Folk.RABBIT -> listOf("늦었다 늦었어", "지금 가고 있어요")
        Folk.OWL -> listOf("제 컴퓨터에선 되는데요", "배포는 내일 하자"); Folk.ROOSTER -> listOf("내일도 일찍 보자고", "다들 어디 갔어?"); Folk.PENGUIN -> listOf("네네, 그럼요 사장님", "명함이 다 떨어졌네"); Folk.FOX -> listOf("영수증 주세요", "십 원이 안 맞아")
        Folk.SLOTH -> listOf("월요일… 싫어", "다 왔으면 깨워 줘"); Folk.DOG -> listOf("넵! 알겠습니다!", "첫 월급 받았어요!"); Folk.RACCOON -> listOf("이거 아직 쓸 만한데", "비품실 열쇠 못 봤어?"); Folk.DEER -> listOf("로고 조금만 더 크게요?", "최종, 진짜최종, 최종2")
        Folk.HIPPO -> listOf("나 때는 말이야", "오늘은 내가 쏜다"); Folk.MOLE -> listOf("벌써 밤이야?", "해가 떠 있네, 낯설다"); Folk.PARROT -> listOf("사랑합니다 고객님", "잠시만 기다려 주세요"); Folk.OTTER -> listOf("한 장 찍을게요", "이건 올려야 해")
    }
    fun name(c: Craft) = when (c) { Craft.ENGINE -> "새 보일러"; Craft.HEADSTART -> "예비 객차"; Craft.PILOT -> "부기관사"; Craft.PLANNER -> "배차 도면"; Craft.NIGHTSHIFT -> "야간 수당"; Craft.HORN -> "큰 기적"; Craft.RAILS -> "새 선로"; Craft.CLERK -> "승강장 안내원" }
    /** What the next step of a craft gives, `level` being the steps there are. */
    fun effect(c: Craft, level: Int) = when (c) {
        Craft.ENGINE -> "모든 수입 ×${number(com.jeiel85.toegeun.core.Rules.BOILER)}"; Craft.HEADSTART -> "새 노선을 ${level + 2}칸으로 출발"; Craft.PILOT -> "보고 있는 동안 알아서 개조"; Craft.PLANNER -> "가장 잘 버는 순서로 한 번에 정렬"
        Craft.NIGHTSHIFT -> "비운 동안 ${10 + 2 * level}시간까지 쌓임"; Craft.HORN -> "기적 부는 동안 ×${number(3.5 + .5 * level)}"; Craft.RAILS -> "열차 속도 +${15 * (level + 1)}%"; Craft.CLERK -> "승객을 넷 가운데서 고름"
    }
    val items = listOf(
        "빨간 구두 한 짝", "오리 머리 우산", "줄무늬 목도리", "낡은 중절모", "보자기 도시락", "먹다 만 생일 케이크", "할머니의 김치 단지", "찌그러진 보온병", "멈춘 회중시계", "필름 사진기", "오르골", "카세트 녹음기",
        "부치지 못한 편지", "이름 없는 사원증", "봉해진 봉투", "꽃 핀 선인장", "해진 토끼 인형", "종이학", "바이올린", "금붕어 어항", "병에 든 별똥별", "빛나는 나침반", "기차가 든 스노볼", "금빛 승차권",
    )
    val shelves = listOf("입고 온 것" to "모든 수입 +25%", "먹고 온 것" to "쌓이는 시간 +2시간", "듣고 보던 것" to "기적 5초 더 오래", "책상에 두던 것" to "열차 속도 +20%", "아끼던 것" to "모든 비용 10% 할인", "꿈에서 본 것" to "역마다 별 하나 더")
    fun name(e: Express) = when (e) { Express.LUNCH -> "점심 급행"; Express.HALF -> "반차 급행"; Express.SHIFT -> "근무 급행" }
    fun name(l: Land) = when (l) { Land.CITY -> "강변 도시"; Land.PADDY -> "물 댄 들녘"; Land.SEA -> "바다 위"; Land.SNOW -> "눈 호수"; Land.BLOSSOM -> "꽃 핀 강"; Land.SALT -> "소금 사막" }
    private fun stops(l: Land) = when (l) {
        Land.CITY -> listOf("가로등역", "유리빌딩역", "막차역", "다리밑역"); Land.PADDY -> listOf("개구리역", "허수아비역", "양수장역", "느티나무역"); Land.SEA -> listOf("등대역", "물때역", "갈매기역", "조개무지역")
        Land.SNOW -> listOf("첫눈역", "장작역", "고드름역", "전나무역"); Land.BLOSSOM -> listOf("꽃비역", "돌다리역", "정자역", "연등역"); Land.SALT -> listOf("소금탑역", "별무리역", "선인장역", "신기루역")
    }
    /** The name of a station, counted from the first of a line (0). */
    fun stop(line: Int, station: Int) = stops(Land.entries[(line + station.coerceIn(0, 9) / 2) % 6])[station.coerceIn(0, 9) % 2 + 2 * (line % 2)]
    fun line(n: Int) = "${n + 1}호선"
    fun goal(g: Goal) = when (g) {
        Goal.TAP_20 -> "칸을 ${g.need}번 눌러 운임 받기"
        Goal.CAR_2, Goal.CAR_3, Goal.CAR_4, Goal.CAR_5, Goal.CAR_6, Goal.CAR_7, Goal.CAR_8, Goal.CAR_9, Goal.CAR_10, Goal.CAR_11, Goal.CAR_12 -> "열차를 ${g.need}칸으로 늘리기"
        Goal.LEVEL_10, Goal.LEVEL_25, Goal.LEVEL_50, Goal.LEVEL_100, Goal.LEVEL_200 -> "한 칸을 ${g.need}단계까지 개조"; Goal.LEVELS_150, Goal.LEVELS_1500, Goal.LEVELS_8000 -> "모두 ${whole(g.need.toLong())}번 개조하기"
        Goal.HORN_1, Goal.HORN_10, Goal.HORN_50 -> "기적 ${g.need}번 울리기"; Goal.STATION_1, Goal.STATION_4, Goal.STATION_15, Goal.STATION_80 -> "역 ${g.need}곳에 도착"; Goal.MOVE_1 -> "칸 순서 바꿔 보기"; Goal.EXPRESS_1, Goal.EXPRESS_5, Goal.EXPRESS_25 -> "급행 ${g.need}번 맞이하기"
        Goal.STAR_3, Goal.STAR_20 -> "별똥별 ${g.need}개 잡기"; Goal.ITEM_4, Goal.ITEM_10, Goal.ITEM_18, Goal.ITEM_24 -> "유실물 ${g.need}가지 모으기"; Goal.SHELF_1, Goal.SHELF_4 -> "유실물 선반 ${g.need}개 채우기"
        Goal.LINE_1, Goal.LINE_2, Goal.LINE_4, Goal.LINE_8 -> "종점 ${g.need}번 도착"; Goal.CRAFT_3 -> "공방에서 ${g.need}번 고치기"
    }
    fun number(x: Double) = "%.2f".format(Locale.ROOT, x).trimEnd('0').trimEnd('.')
    /** The colours a train can be painted in: what each is called, and what it costs in stars (-1: it comes with the starter pack). */
    val coats = listOf("주홍" to 0, "솔숲" to 300, "눈밤" to 300, "한밤" to -1)
}
