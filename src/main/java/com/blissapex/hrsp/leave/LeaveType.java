package com.blissapex.hrsp.leave;

import com.blissapex.hrsp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "leave_types", uniqueConstraints = {
        @UniqueConstraint(name = "uk_leave_types_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_leave_types_name", columnNames = "name")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveType extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "default_days_per_year", nullable = false)
    private Integer defaultDaysPerYear;

    @Column(nullable = false)
    @Builder.Default
    private boolean paid = true;

    @Column(name = "carry_forward", nullable = false)
    @Builder.Default
    private boolean carryForward = false;

    @Column(length = 400)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
