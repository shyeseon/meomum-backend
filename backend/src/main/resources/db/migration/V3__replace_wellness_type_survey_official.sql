-- docs/SURVEY_RULES.md 1장 "웰니스 유형(8문항)" 공식 설계로 V2 시드를 교체한다.
-- V2는 프론트 프로토타입(data.js) 문항을 그대로 옮긴 임시 버전이었고, 선택지-유형이 1:1이라
-- 문서가 정의한 주/부유형 이중 매핑·정규화 채점을 표현할 수 없었다.
--
-- scoring_config 설명
--   score          : 선택지 하나를 고르면 주유형에 부여하는 원점수.
--                    문서는 "논문 요인적재량 × 10"을 쓰라고 하지만, 문항별 실제 적재량 매핑표는
--                    아직 확정되지 않았다(문서 8-9번째 줄 TODO). 그때까지는 적재량=1로 두고
--                    전 문항에 균등 배점(10점)을 적용한다 — scoring_version이 오르면 이 값도 바뀐다.
--   subTypeRatio   : 이중 매핑 선택지의 부유형 배점 비율(문서 예시값 0.5).
--   maxScore       : 유형별로 8문항을 전부 그 유형에 가장 유리하게 답했을 때 받을 수 있는 원점수 합.
--                    아래 문항·선택지 매핑(주=10점, 부=10*0.5=5점)을 그대로 합산해 산출했다
--                    (FOREST=75, WATER=75, INNER=80, ACTIVITY=80 — FOREST/WATER는 이중 매핑에
--                    걸린 문항이 많아 최대 획득 가능 점수가 더 낮다. 문서 205번째 줄 참고).
--   tieBreaker     : 정규화 점수가 동점일 때 Q5~Q8(감각·선호 문항) 원점수가 높은 유형을 우선한다.

DELETE FROM survey_questions WHERE survey_id = 'SVYWELLNESSTYPE00000000010';
DELETE FROM survey_definitions WHERE survey_id = 'SVYWELLNESSTYPE00000000010';

INSERT INTO survey_definitions (survey_id, survey_kind, survey_phase, version, scoring_version, scoring_config, status, effective_from, source_ref)
VALUES (
    'SVYWELLNESSTYPE00000000010', 'WELLNESS_TYPE', NULL, 'v1', 'v1',
    '{
       "score": 10,
       "subTypeRatio": 0.5,
       "maxScore": {"FOREST": 75, "WATER": 75, "INNER": 80, "ACTIVITY": 80},
       "tieBreaker": "SENSORY_PREFERENCE"
     }'::jsonb,
    'ACTIVE', now(),
    'Lee & Kim (2023) 웰니스 관광 동기 요인 구조를 참고해 서비스 목적에 맞게 재구성. 검증된 유형 분류가 아님(docs/SURVEY_RULES.md 1장)'
);

INSERT INTO survey_questions (question_id, survey_id, question_code, dimension_code, question_text, scale_min, scale_max, options_json, display_order)
VALUES
('QSNWELLNESSTYPE01000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q1', 'MOTIVATION',
 '지금 여행이 필요한 가장 큰 이유는?', 1, 4,
 '[
   {"optionCode":"A","text":"지친 몸과 마음을 회복하고 싶어서","typeCode":"FOREST","subTypeCode":"WATER"},
   {"optionCode":"B","text":"몸을 움직여 활력을 되찾고 싶어서","typeCode":"ACTIVITY","subTypeCode":null},
   {"optionCode":"C","text":"나를 돌아보는 시간이 필요해서","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"D","text":"새로운 경험으로 환기하고 싶어서","typeCode":"ACTIVITY","subTypeCode":"WATER"}
 ]'::jsonb, 1),

('QSNWELLNESSTYPE02000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q2', 'MOTIVATION',
 '여행에서 가장 채우고 싶은 것은?', 1, 4,
 '[
   {"optionCode":"A","text":"혼자만의 고요한 시간","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"B","text":"자연이 주는 위로","typeCode":"FOREST","subTypeCode":null},
   {"optionCode":"C","text":"몸이 개운해지는 감각","typeCode":"WATER","subTypeCode":"ACTIVITY"},
   {"optionCode":"D","text":"함께하는 사람과의 교감","typeCode":"ACTIVITY","subTypeCode":null}
 ]'::jsonb, 2),

('QSNWELLNESSTYPE03000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q3', 'MOTIVATION',
 '스트레스가 쌓였을 때 나는?', 1, 4,
 '[
   {"optionCode":"A","text":"조용한 곳에서 혼자 정리한다","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"B","text":"밖으로 나가 걷거나 움직인다","typeCode":"ACTIVITY","subTypeCode":"FOREST"},
   {"optionCode":"C","text":"따뜻한 물에 몸을 담근다","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"D","text":"잠을 자거나 아무것도 안 한다","typeCode":"WATER","subTypeCode":"FOREST"}
 ]'::jsonb, 3),

('QSNWELLNESSTYPE04000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q4', 'MOTIVATION',
 '여행 후 어떤 상태가 되고 싶나요?', 1, 4,
 '[
   {"optionCode":"A","text":"마음이 비워지고 정리된 상태","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"B","text":"몸이 가볍고 개운한 상태","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"C","text":"에너지가 충전된 상태","typeCode":"ACTIVITY","subTypeCode":null},
   {"optionCode":"D","text":"자연에 안긴 듯 편안한 상태","typeCode":"FOREST","subTypeCode":null}
 ]'::jsonb, 4),

('QSNWELLNESSTYPE05000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q5', 'SENSORY',
 '가장 마음이 편안해지는 풍경은?', 1, 4,
 '[
   {"optionCode":"A","text":"울창한 숲과 나무 사이 햇살","typeCode":"FOREST","subTypeCode":null},
   {"optionCode":"B","text":"잔잔한 바다나 호수","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"C","text":"고요한 사찰이나 한옥 마당","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"D","text":"탁 트인 능선과 하늘","typeCode":"ACTIVITY","subTypeCode":null}
 ]'::jsonb, 5),

('QSNWELLNESSTYPE06000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q6', 'SENSORY',
 '여행지에서 아침에 눈 뜨면 하고 싶은 것은?', 1, 4,
 '[
   {"optionCode":"A","text":"숲길 산책","typeCode":"FOREST","subTypeCode":null},
   {"optionCode":"B","text":"온천이나 스파","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"C","text":"명상이나 요가","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"D","text":"트레킹이나 러닝","typeCode":"ACTIVITY","subTypeCode":null}
 ]'::jsonb, 6),

('QSNWELLNESSTYPE07000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q7', 'SENSORY',
 '몸과 마음이 회복된다고 느끼는 순간은?', 1, 4,
 '[
   {"optionCode":"A","text":"흙길을 밟으며 나무 냄새를 맡을 때","typeCode":"FOREST","subTypeCode":null},
   {"optionCode":"B","text":"물속에서 몸에 힘을 뺄 때","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"C","text":"호흡에만 집중하게 될 때","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"D","text":"땀 흘리고 난 뒤의 개운함","typeCode":"ACTIVITY","subTypeCode":null}
 ]'::jsonb, 7),

('QSNWELLNESSTYPE08000000000', 'SVYWELLNESSTYPE00000000010', 'TYPE_Q8', 'SENSORY',
 '여행의 속도를 고른다면?', 1, 4,
 '[
   {"optionCode":"A","text":"한곳에 오래 머물며 느리게","typeCode":"FOREST","subTypeCode":"INNER"},
   {"optionCode":"B","text":"쉼 중심으로 여유롭게","typeCode":"WATER","subTypeCode":null},
   {"optionCode":"C","text":"고요하지만 밀도 있게","typeCode":"INNER","subTypeCode":null},
   {"optionCode":"D","text":"부지런히 움직이며 알차게","typeCode":"ACTIVITY","subTypeCode":null}
 ]'::jsonb, 8);
