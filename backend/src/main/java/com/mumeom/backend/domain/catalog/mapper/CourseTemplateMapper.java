package com.mumeom.backend.domain.catalog.mapper;

import com.mumeom.backend.domain.catalog.entity.CourseTemplate;
import com.mumeom.backend.domain.catalog.entity.TemplateItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface CourseTemplateMapper {

    Optional<CourseTemplate> findById(@Param("templateId") String templateId);

    List<TemplateItem> findItemsByTemplate(@Param("templateId") String templateId);
}
