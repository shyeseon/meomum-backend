package com.mumeom.backend.domain.record.dto;

/** presigned S3 업로드 URL 발급 응답. uploadUrl로 PUT하면 photoUrl에서 바로 조회할 수 있게 된다. */
public record PhotoUploadUrlResponse(String uploadUrl, String objectKey, String photoUrl) {
}
