package com.mumeom.backend.domain.feed.dto;

/** 내가 이 여행을 공유했는지 조회/공유 응답. shareId만 있으면 "공유 취소" 버튼에 그대로 쓸 수 있다. */
public record MyShareResponse(String shareId) {
}
