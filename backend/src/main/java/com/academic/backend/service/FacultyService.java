package com.academic.backend.service;

import com.academic.backend.dto.FacultyResponse;
import com.academic.backend.entity.Employee;
import com.academic.backend.repository.EmployeeRepository;
import com.academic.backend.repository.FacultyCourseRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.academic.backend.dto.UpdateFacultyRequest;
import com.academic.backend.entity.Course;
import com.academic.backend.entity.Department;
import com.academic.backend.entity.FacultyCourse;
import com.academic.backend.repository.CourseRepository;
import com.academic.backend.repository.DepartmentRepository;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FacultyService {

    private final EmployeeRepository employeeRepository;
    private final FacultyCourseRepository facultyCourseRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final EntityManager entityManager;

    public List<FacultyResponse> getFaculty() {
        List<Employee> employees = employeeRepository
                .findAllByOrderByFirstNameAscLastNameAsc();

        if (employees.isEmpty()) {
            return List.of();
        }

        List<Long> employeeIds = employees.stream()
                .map(Employee::getId)
                .toList();

        List<FacultyCourse> assignments = facultyCourseRepository
                .findByEmployee_IdIn(employeeIds);

        Map<Long, List<Long>> coursesByEmployee = new HashMap<>();

        for (FacultyCourse assignment : assignments) {
            Long employeeId = assignment.getEmployee().getId();
            Long courseId = assignment.getCourse().getId();

            coursesByEmployee
                    .computeIfAbsent(employeeId, key -> new ArrayList<>())
                    .add(courseId);
        }

        coursesByEmployee.values().forEach(
                courseIds -> courseIds.sort(Long::compareTo)
        );

        return employees.stream()
                .map(employee -> toResponse(
                        employee,
                        coursesByEmployee.getOrDefault(
                                employee.getId(), List.of()
                        )
                ))
                .toList();
    }

    public FacultyResponse getFacultyById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty member not found."
                ));

        return toResponse(employee);
    }

    @Transactional
    public FacultyResponse updateFaculty(
            Long id,
            UpdateFacultyRequest request
    ) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Faculty member not found."
                ));

        if (!employee.getVersion().equals(request.version())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This faculty record was changed by another admin. Reload it before saving again."
            );
        }

        String employeeId = request.employeeId().trim();
        String email = request.email().trim();

        if (employeeRepository.existsByEmployeeIdIgnoreCaseAndIdNot(
                employeeId, id
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This employee ID is already assigned to another faculty member."
            );
        }

        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email is already assigned to another faculty member."
            );
        }

        Department department = departmentRepository
                .findById(request.departmentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The selected department does not exist."
                ));

        if (new HashSet<>(request.courseIds()).size()
                != request.courseIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The same course cannot be assigned more than once."
            );
        }

        List<Course> courses = courseRepository.findAllById(
                request.courseIds()
        );

        if (courses.size() != request.courseIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more selected courses do not exist."
            );
        }

        int updatedRows = employeeRepository.advanceVersion(
                id, request.version()
        );

        if (updatedRows != 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This faculty record was changed by another admin. "
                            + "Reload it before saving again."
            );
        }

        entityManager.refresh(employee);

        facultyCourseRepository.deleteByEmployee_Id(id);
        facultyCourseRepository.flush();

        employee.setEmployeeId(employeeId);
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(email);
        employee.setTitle(request.title().trim());
        employee.setDepartment(department);

        employeeRepository.save(employee);

        List<FacultyCourse> assignments = courses.stream()
                .map(course -> new FacultyCourse(employee, course))
                .toList();

        facultyCourseRepository.saveAll(assignments);
        facultyCourseRepository.flush();

        return toResponse(employee);
    }

    private FacultyResponse toResponse(Employee employee) {
        List<Long> courseIds = facultyCourseRepository
                .findByEmployee_Id(employee.getId())
                .stream()
                .map(assignment -> assignment.getCourse().getId())
                .sorted()
                .toList();

        return toResponse(employee, courseIds);
    }

    private FacultyResponse toResponse(Employee employee, List<Long> courseIds) {

        return new FacultyResponse(
                employee.getId(),
                employee.getVersion(),
                employee.getEmployeeId(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getEmail(),
                employee.getTitle(),
                employee.getDepartment().getId(),
                employee.getDepartment().getName(),
                employee.getPhotographPath(),
                courseIds
        );
    }
}