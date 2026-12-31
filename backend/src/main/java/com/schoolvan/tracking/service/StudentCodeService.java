package com.schoolvan.tracking.service;

import com.schoolvan.tracking.config.AppProperties;
import com.schoolvan.tracking.entity.StudentCodeSequence;
import com.schoolvan.tracking.repository.StudentCodeSequenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates concurrency-safe unique Student IDs such as KL2027001.
 */
@Service
public class StudentCodeService {

    private final StudentCodeSequenceRepository sequenceRepository;
    private final AppProperties properties;

    public StudentCodeService(StudentCodeSequenceRepository sequenceRepository, AppProperties properties) {
        this.sequenceRepository = sequenceRepository;
        this.properties = properties;
    }

    @Transactional
    public String nextStudentCode() {
        String prefix = properties.studentCode().prefix();
        int year = properties.studentCode().academicYear();
        StudentCodeSequence seq = sequenceRepository.findForUpdate(prefix, year)
                .orElseGet(() -> sequenceRepository.saveAndFlush(new StudentCodeSequence(prefix, year, 1)));
        int current = seq.getNextSeq();
        seq.setNextSeq(current + 1);
        sequenceRepository.save(seq);
        return String.format("%s%d%03d", prefix, year, current);
    }
}
