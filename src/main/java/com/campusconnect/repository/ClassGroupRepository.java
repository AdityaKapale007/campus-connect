package com.campusconnect.repository;

import com.campusconnect.entity.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, Long> {
    List<ClassGroup> findByDepartmentId(Long departmentId);
    List<ClassGroup> findByCourseId(Long courseId);
}
