package com.mumeom.backend.domain.batch.service;

import com.mumeom.backend.domain.batch.entity.AccountDeletionJob;
import com.mumeom.backend.domain.batch.mapper.AccountDeletionJobMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * PENDING -> DB_PURGED -> STORAGE_PURGED -> CACHE_PURGED -> COMPLETED.
 * 자식 테이블 -> trips 하위 -> users 순으로 삭제한다. 대량 데이터는 배치 단위로 나눠 삭제해 긴 락을 피한다.
 * TODO: 각 단계 실제 삭제 SQL/오브젝트 스토리지·캐시 파기 로직은 docs/SECURITY.md 확정 후 구현한다.
 */
@Component
public class AccountDeletionWorker {

    private static final Logger log = LoggerFactory.getLogger(AccountDeletionWorker.class);

    private final AccountDeletionJobMapper accountDeletionJobMapper;

    public AccountDeletionWorker(AccountDeletionJobMapper accountDeletionJobMapper) {
        this.accountDeletionJobMapper = accountDeletionJobMapper;
    }

    @Scheduled(fixedDelayString = "PT60S")
    @Transactional
    public void processDueJobs() {
        List<AccountDeletionJob> jobs = accountDeletionJobMapper.findDueJobs(20);
        for (AccountDeletionJob job : jobs) {
            log.info("account deletion stub processed jobId={} status={}", job.getDeletionJobId(), job.getStatus());
            // TODO: 단계별 삭제 수행 후 상태 갱신
        }
    }
}
