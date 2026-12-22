package com.blissapex.hrsp.designation;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.department.Department;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "designations", indexes = {
        @Index(name = "idx_designations_active", columnList = "active"),
        @Index(name = "idx_designations_department", columnList = "department_id")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_designations_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_designations_title", columnNames = "title")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Designation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 50)
    private String level;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
