-- 웰니스 유형 검사(WELLNESS_TYPE) 설문 정의 + 8문항 시드.
-- scoring_config는 4유형(FOREST/WATER/INNER/ACTIVE) 채점 로직 확정 전까지 빈 객체로 둔다.
-- (WellnessTypeServiceImpl.submitCheck는 아직 TODO 스켈레톤 — docs/SURVEY_RULES.md 확정 후 채점 반영)

INSERT INTO survey_definitions (survey_id, survey_kind, survey_phase, version, scoring_version, scoring_config, status, effective_from, source_ref)
VALUES ('SVYWELLNESSTYPE00000000010', 'WELLNESS_TYPE', NULL, 'v1', 'v1', '{}'::jsonb, 'ACTIVE', now(), NULL);

INSERT INTO survey_questions (question_id, survey_id, question_code, dimension_code, question_text, scale_min, scale_max, options_json, display_order)
VALUES
('QSNWELLNESSTYPE01000000000', 'SVYWELLNESSTYPE00000000010', 'Q1', NULL,
 '휴식이 필요할 때 가장 먼저 떠오르는 장소는 어디인가요?', 1, 4,
 '[
   {"optionCode":"A","text":"햇살이 스며드는 조용한 숲속","typeCode":"FOREST"},
   {"optionCode":"B","text":"파도 소리가 들리는 해변가","typeCode":"WATER"},
   {"optionCode":"C","text":"향기 가득한 명상 공간","typeCode":"INNER"},
   {"optionCode":"D","text":"탁 트인 산길 트레킹 코스","typeCode":"ACTIVE"}
 ]'::jsonb, 1),

('QSNWELLNESSTYPE02000000000', 'SVYWELLNESSTYPE00000000010', 'Q2', NULL,
 '스트레스를 받을 때 가장 효과적인 해소법은 무엇인가요?', 1, 4,
 '[
   {"optionCode":"A","text":"나무 사이를 천천히 산책하며 깊은 호흡하기","typeCode":"FOREST"},
   {"optionCode":"B","text":"따뜻한 물에 몸을 담그고 생각 비우기","typeCode":"WATER"},
   {"optionCode":"C","text":"조용한 공간에서 눈을 감고 명상하기","typeCode":"INNER"},
   {"optionCode":"D","text":"가볍게 땀 흘리며 몸을 움직이기","typeCode":"ACTIVE"}
 ]'::jsonb, 2),

('QSNWELLNESSTYPE03000000000', 'SVYWELLNESSTYPE00000000010', 'Q3', NULL,
 '이상적인 아침 루틴에 가장 가까운 것은 무엇인가요?', 1, 4,
 '[
   {"optionCode":"A","text":"창문을 열고 숲 내음을 맡으며 차 한 잔","typeCode":"FOREST"},
   {"optionCode":"B","text":"따뜻한 샤워로 몸을 깨우고 하루 시작","typeCode":"WATER"},
   {"optionCode":"C","text":"10분 명상으로 마음을 고요하게","typeCode":"INNER"},
   {"optionCode":"D","text":"아침 조깅으로 에너지 충전","typeCode":"ACTIVE"}
 ]'::jsonb, 3),

('QSNWELLNESSTYPE04000000000', 'SVYWELLNESSTYPE00000000010', 'Q4', NULL,
 '여행에서 가장 기억에 남는 순간은?', 1, 4,
 '[
   {"optionCode":"A","text":"이른 아침, 안개 낀 숲속을 혼자 걷던 순간","typeCode":"FOREST"},
   {"optionCode":"B","text":"노을 빛에 물든 바다를 바라보던 순간","typeCode":"WATER"},
   {"optionCode":"C","text":"조용한 사찰에서 잠시 눈을 감았던 순간","typeCode":"INNER"},
   {"optionCode":"D","text":"정상에 올라 탁 트인 전망을 바라보던 순간","typeCode":"ACTIVE"}
 ]'::jsonb, 4),

('QSNWELLNESSTYPE05000000000', 'SVYWELLNESSTYPE00000000010', 'Q5', NULL,
 '몸과 마음이 가장 편안할 때는?', 1, 4,
 '[
   {"optionCode":"A","text":"나뭇잎 소리와 새소리만 들릴 때","typeCode":"FOREST"},
   {"optionCode":"B","text":"물소리나 빗소리를 들으며 쉴 때","typeCode":"WATER"},
   {"optionCode":"C","text":"완전한 고요 속에 있을 때","typeCode":"INNER"},
   {"optionCode":"D","text":"적당히 몸을 쓰고 난 후 뿌듯할 때","typeCode":"ACTIVE"}
 ]'::jsonb, 5),

('QSNWELLNESSTYPE06000000000', 'SVYWELLNESSTYPE00000000010', 'Q6', NULL,
 '치유 여행의 핵심 키워드를 고른다면?', 1, 4,
 '[
   {"optionCode":"A","text":"초록빛 · 고요함 · 피톤치드","typeCode":"FOREST"},
   {"optionCode":"B","text":"온기 · 부드러움 · 흐름","typeCode":"WATER"},
   {"optionCode":"C","text":"내면 · 알아차림 · 호흡","typeCode":"INNER"},
   {"optionCode":"D","text":"활력 · 땀 · 성취감","typeCode":"ACTIVE"}
 ]'::jsonb, 6),

('QSNWELLNESSTYPE07000000000', 'SVYWELLNESSTYPE00000000010', 'Q7', NULL,
 '함께하고 싶은 여행 동반자는?', 1, 4,
 '[
   {"optionCode":"A","text":"말 없이 같은 공간을 걸어주는 사람","typeCode":"FOREST"},
   {"optionCode":"B","text":"함께 온천에 몸을 담그며 수다 떠는 사람","typeCode":"WATER"},
   {"optionCode":"C","text":"나만의 시간을 존중해주는 사람","typeCode":"INNER"},
   {"optionCode":"D","text":"함께 땀 흘리며 즐겁게 움직이는 사람","typeCode":"ACTIVE"}
 ]'::jsonb, 7),

('QSNWELLNESSTYPE08000000000', 'SVYWELLNESSTYPE00000000010', 'Q8', NULL,
 '여행 후 가장 바라는 변화는?', 1, 4,
 '[
   {"optionCode":"A","text":"몸과 마음이 자연처럼 차분해지는 것","typeCode":"FOREST"},
   {"optionCode":"B","text":"쌓였던 긴장이 물처럼 흘러가는 것","typeCode":"WATER"},
   {"optionCode":"C","text":"내면이 맑아지고 집중력이 높아지는 것","typeCode":"INNER"},
   {"optionCode":"D","text":"에너지가 충전되어 일상에 활력이 생기는 것","typeCode":"ACTIVE"}
 ]'::jsonb, 8);
