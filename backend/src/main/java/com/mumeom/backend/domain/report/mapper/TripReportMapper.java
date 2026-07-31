package com.mumeom.backend.domain.report.mapper;

import com.mumeom.backend.domain.report.entity.ReportDetail;
import com.mumeom.backend.domain.report.entity.TripReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TripReportMapper {

    void insert(TripReport report);

    void insertDetail(ReportDetail detail);

    Optional<TripReport> findByTrip(@Param("tripId") String tripId);

    List<ReportDetail> findDetailsByReport(@Param("reportId") String reportId);
}
