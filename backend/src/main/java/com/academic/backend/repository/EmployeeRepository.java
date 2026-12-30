package com.academic.backend.repository;

import com.academic.backend.entity.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @EntityGraph(attributePaths = "department")
    List<Employee> findAllByOrderByFirstNameAscLastNameAsc();
    //this loads departments together with employees

    boolean existsByEmployeeIdIgnoreCaseAndIdNot(
            String employeeId,
            Long id
    );

    boolean existsByEmailIgnoreCaseAndIdNot(
            String email,
            Long id
    );

    @Modifying
    @Query("""
            UPDATE Employee e
            SET e.version = e.version + 1
            WHERE e.id = :id AND e.version = :expectedVersion
            """)
    int advanceVersion(
            @Param("id") Long id,
            @Param("expectedVersion") Long expectedVersion
    );
}