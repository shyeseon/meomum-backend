package com.mumeom.backend.domain.report.mapper;

import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface ReportGenerationJobMapper {

    void insert(ReportGenerationJob job);

    Optional<ReportGenerationJob> findActiveByTrip(@Param("tripId") String tripId);

    Optional<ReportGenerationJob> findById(@Param("jobId") String jobId);

    /** FOR UPDATE SKIP LOCKED로 멀티 인스턴스 워커 경합을 방지한다. */
    List<ReportGenerationJob> lockNextPending(@Param("limit") int limit, @Param("lockedBy") String lockedBy);

    void markGenerating(@Param("jobId") String jobId, @Param("lockedBy") String lockedBy);

    void markSucceeded(@Param("jobId") String jobId, @Param("status") String status);

    void markFailedForRetry(@Param("jobId") String jobId, @Param("errorCode") String errorCode,
                             @Param("nextRetryAt") java.time.Instant nextRetryAt);
}
