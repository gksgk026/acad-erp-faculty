package com.academic.backend.repository;

import com.academic.backend.entity.FacultyCourse;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultyCourseRepository extends JpaRepository<FacultyCourse, Long> {

    @EntityGraph(attributePaths = "course")
    List<FacultyCourse> findByEmployee_Id(Long employeeId);

    void deleteByEmployee_Id(Long employeeId);

    @EntityGraph(attributePaths = "course")
    List<FacultyCourse> findByEmployee_IdIn(List<Long> employeeIds);
    //This fetches course assignments for a list of employee IDs, instead of one employee at a time.
}
