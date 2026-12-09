package com.woolu.osusu;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OsusuPayoutRepository extends JpaRepository<OsusuPayout, UUID> {

    List<OsusuPayout> findByInstitutionIdOrderBySeq(UUID institutionId);
}
