package com.mumeom.backend.common.storage;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

/**
 * 일정 후기(셋로그) 사진 업로드용 S3 presigned URL 발급.
 * AGENTS.md 절대규칙 2번의 예외(프로필 사진 + 일정 후기 사진)로 승인된 용도로만 쓴다 —
 * 사진 바이너리는 이 서버를 거치지 않고 프론트엔드가 presigned URL로 S3에 직접 PUT한다.
 * 조회는 버킷 정책으로 setlogs/*, profiles/* 경로만 공개 읽기를 허용해 공개 URL을 그대로 쓴다
 * (버킷 자체는 계속 "퍼블릭 액세스 차단" 상태를 유지 — 정책으로 열어준 경로만 공개됨).
 */
@Component
public class PhotoStorageService {

    private static final Map<String, String> CONTENT_TYPE_EXTENSION = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final String bucket;
    private final String accessKey;
    private final String secretKey;
    private final String region;
    private final String publicBaseUrl;
    private final String endpoint;
    private final long uploadUrlExpireMinutes;

    /** 서명 자체는 로컬 연산이라 재사용해도 안전하다 — 요청마다 새로 만들지 않고 빈 생애주기 동안 하나만 쓴다. */
    private final S3Presigner presigner;

    public PhotoStorageService(@Value("${mumeom.object-storage.bucket:}") String bucket,
                                @Value("${mumeom.object-storage.access-key:}") String accessKey,
                                @Value("${mumeom.object-storage.secret-key:}") String secretKey,
                                @Value("${mumeom.object-storage.region:ap-northeast-2}") String region,
                                @Value("${mumeom.object-storage.public-base-url:}") String publicBaseUrl,
                                @Value("${mumeom.object-storage.endpoint:}") String endpoint,
                                @Value("${mumeom.object-storage.upload-url-expire-minutes:10}") long uploadUrlExpireMinutes) {
        this.bucket = bucket;
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.region = region;
        this.publicBaseUrl = publicBaseUrl;
        this.endpoint = endpoint;
        this.uploadUrlExpireMinutes = uploadUrlExpireMinutes;
        if (accessKey.isBlank() != secretKey.isBlank()) {
            throw new IllegalArgumentException("object storage access key and secret key must be configured together");
        }
        this.presigner = bucket.isBlank() ? null : buildPresigner();
    }

    /** 셋로그 사진 하나를 올릴 새 오브젝트 키와, 거기 PUT할 수 있는 presigned URL을 만든다. */
    public PresignedUpload createSetlogPhotoUploadUrl(String userId, String contentType) {
        if (presigner == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "사진 업로드가 아직 설정되지 않았습니다.");
        }
        String extension = CONTENT_TYPE_EXTENSION.getOrDefault(contentType, "jpg");
        String objectKey = "setlogs/%s/%s.%s".formatted(userId, Ulid.generate(), extension);

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(uploadUrlExpireMinutes))
                .putObjectRequest(putRequest)
                .build();
        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
        return new PresignedUpload(presigned.url().toString(), objectKey, publicUrl(objectKey));
    }

    /** 이미 올라간 오브젝트 키를 화면에서 바로 쓸 수 있는 공개 URL로 조립한다. */
    public String publicUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) return null;
        if (!publicBaseUrl.isBlank()) {
            return stripTrailingSlash(publicBaseUrl) + "/" + objectKey;
        }
        if (!endpoint.isBlank()) {
            return stripTrailingSlash(endpoint) + "/" + bucket + "/" + objectKey;
        }
        return "https://%s.s3.%s.amazonaws.com/%s".formatted(bucket, region, objectKey);
    }

    private S3Presigner buildPresigner() {
        AwsCredentialsProvider credentialsProvider = accessKey.isBlank()
                ? DefaultCredentialsProvider.create()
                : StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
        S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(region))
                .credentialsProvider(credentialsProvider);
        if (!endpoint.isBlank()) {
            builder = builder.endpointOverride(URI.create(endpoint));
        }
        return builder.build();
    }

    private String stripTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    @PreDestroy
    void close() {
        if (presigner != null) {
            presigner.close();
        }
    }

    public record PresignedUpload(String uploadUrl, String objectKey, String photoUrl) {
    }
}
