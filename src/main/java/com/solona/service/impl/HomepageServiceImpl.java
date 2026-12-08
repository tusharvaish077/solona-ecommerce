package com.solona.service.impl;

import com.solona.dto.CreateHomepageSectionRequest;
import com.solona.dto.HomepageSectionResponse;
import com.solona.dto.UpdateHomepageSectionRequest;
import com.solona.exception.ResourceNotFoundException;
import com.solona.mapper.HomepageSectionMapper;
import com.solona.modal.HomepageSection;
import com.solona.repository.HomepageSectionRepository;
import com.solona.service.HomepageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HomepageServiceImpl implements HomepageService {

    private final HomepageSectionRepository repository;
    private final HomepageSectionMapper mapper;

    public HomepageServiceImpl(HomepageSectionRepository repository,
                               HomepageSectionMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    private HomepageSection getEntityById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Homepage Section not found with id : " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HomepageSectionResponse> getEnabledSections() {
        List<HomepageSection> sections =
                repository.findActiveSections(LocalDateTime.now());
        return mapper.toResponseList(sections);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HomepageSectionResponse> getAllSections() {
        List<HomepageSection> sections =
                repository.findAllByOrderByDisplayOrderAsc();
        return mapper.toResponseList(sections);
    }

    @Override
    @Transactional(readOnly = true)
    public HomepageSectionResponse getSectionById(Long id) {
        return mapper.toResponse(getEntityById(id));
    }

    @Override
    @Transactional
    public HomepageSectionResponse createSection(CreateHomepageSectionRequest request) {
        HomepageSection section = mapper.toEntity(request);
        section = repository.save(section);
        return mapper.toResponse(section);
    }

    @Override
    @Transactional
    public HomepageSectionResponse updateSection(Long id,
                                                 UpdateHomepageSectionRequest request) {
        HomepageSection section = getEntityById(id);
        mapper.updateEntity(section, request);
        section = repository.save(section);
        return mapper.toResponse(section);
    }

    @Override
    @Transactional
    public void deleteSection(Long id) {
        HomepageSection section = getEntityById(id);
        repository.delete(section);
    }

    @Override
    @Transactional
    public List<HomepageSectionResponse> reorderSections(List<Long> orderedSectionIds) {
        if (orderedSectionIds == null || orderedSectionIds.isEmpty()) {
            return getAllSections();
        }

        Map<Long, HomepageSection> sectionMap = repository.findAllById(orderedSectionIds)
                .stream()
                .collect(Collectors.toMap(HomepageSection::getId, Function.identity()));

        List<HomepageSection> updated = new ArrayList<>(orderedSectionIds.size());
        for (int i = 0; i < orderedSectionIds.size(); i++) {
            Long sectionId = orderedSectionIds.get(i);
            HomepageSection section = sectionMap.get(sectionId);
            if (section == null) {
                throw new ResourceNotFoundException(
                        "Homepage Section not found with id : " + sectionId);
            }
            section.setDisplayOrder(i + 1);
            updated.add(section);
        }

        repository.saveAll(updated);

        return mapper.toResponseList(
                repository.findAllByOrderByDisplayOrderAsc()
        );
    }

    @Override
    @Transactional
    public HomepageSectionResponse updateDisplayOrder(Long id, Integer displayOrder) {
        HomepageSection section = getEntityById(id);
        section.setDisplayOrder(displayOrder);
        section = repository.save(section);
        return mapper.toResponse(section);
    }

    @Override
    @Transactional
    public HomepageSectionResponse updateStatus(Long id, Boolean enabled) {
        HomepageSection section = getEntityById(id);
        section.setEnabled(enabled);
        section = repository.save(section);
        return mapper.toResponse(section);
    }

    @Override
    @Transactional
    public HomepageSectionResponse enableSection(Long id) {
        return updateStatus(id, Boolean.TRUE);
    }

    @Override
    @Transactional
    public HomepageSectionResponse disableSection(Long id) {
        return updateStatus(id, Boolean.FALSE);
    }
}