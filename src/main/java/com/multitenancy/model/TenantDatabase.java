package com.multitenancy.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tenant_databases")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantDatabase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private Long tenantId;

    @Column(name = "db_name", nullable = false)
    private String dbName;

    @Column(name = "db_username", nullable = false)
    private String dbUsername;

    @Column(name = "db_password", nullable = false)
    private String dbPassword;

    @Column(name = "maximum_pool_size")
    private Integer maximumPoolSize;

    @Column(name = "minimum_idle")
    private Integer minimumIdle;

    @Column(name = "status")
    private String status;
}
