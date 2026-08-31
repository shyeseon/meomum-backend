-- 프로그램/시설 반경 검색(주변 프로그램 추천, 맛집·숙소·관광지 추천)에 PostGIS 거리 계산을 쓰기 위해 확장을 켠다.
-- facilities.map_x/map_y(경도/위도, WGS84)를 그대로 두고 조회 시점에 geography로 캐스팅해서 쓴다
-- (174개 규모라 별도 geometry 컬럼·공간 인덱스 없이도 충분히 빠르다).
CREATE EXTENSION IF NOT EXISTS postgis;
