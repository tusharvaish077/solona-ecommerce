package com.solona.repository;

import com.solona.domain.SectionType;
import com.solona.modal.HomepageSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface HomepageSectionRepository extends JpaRepository<HomepageSection, Long> {
    List<HomepageSection> findByEnabledTrueOrderByDisplayOrderAsc();

    List<HomepageSection> findAllByOrderByDisplayOrderAsc();

    List<HomepageSection> findBySectionType(SectionType sectionType);

    @Query("""
    SELECT s FROM HomepageSection s
    WHERE s.enabled = true
      AND (s.startAt IS NULL OR s.startAt <= :now)
      AND (s.endAt IS NULL OR s.endAt >= :now)
    ORDER BY s.displayOrder ASC
""")
    List<HomepageSection> findActiveSections(@Param("now") LocalDateTime now);
}
