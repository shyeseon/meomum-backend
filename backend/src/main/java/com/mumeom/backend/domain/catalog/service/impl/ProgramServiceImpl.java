package com.mumeom.backend.domain.catalog.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import com.mumeom.backend.domain.catalog.service.ProgramService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProgramServiceImpl implements ProgramService {

    private final ProgramMapper programMapper;

    public ProgramServiceImpl(ProgramMapper programMapper) {
        this.programMapper = programMapper;
    }

    @Override
    public Program getById(String programId) {
        return programMapper.findById(programId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "프로그램을 찾을 수 없습니다."));
    }

    @Override
    public List<Program> getSelectableByFacility(String facilityId) {
        return programMapper.findSelectableByFacility(facilityId);
    }
}
