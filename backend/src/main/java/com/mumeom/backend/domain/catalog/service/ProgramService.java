package com.mumeom.backend.domain.catalog.service;

import com.mumeom.backend.domain.catalog.entity.Program;

import java.util.List;

public interface ProgramService {

    Program getById(String programId);

    List<Program> getSelectableByFacility(String facilityId);
}
