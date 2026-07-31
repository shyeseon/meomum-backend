package com.mumeom.backend.domain.batch.mapper;

import com.mumeom.backend.domain.batch.entity.AccountDeletionJob;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AccountDeletionJobMapper {

    void insert(AccountDeletionJob job);

    List<AccountDeletionJob> findDueJobs(@Param("limit") int limit);

    void updateStatus(@Param("deletionJobId") String deletionJobId, @Param("status") String status);
}
