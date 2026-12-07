package com.woolu.account;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    @Query("select a from Account a join fetch a.institution where a.member.id = :memberId order by a.createdAt")
    List<Account> findAllForMember(@Param("memberId") UUID memberId);

    @Query("select a from Account a join fetch a.institution where a.member.id = :memberId and a.type = :type and a.status = :status order by a.createdAt")
    List<Account> findByMemberTypeAndStatus(@Param("memberId") UUID memberId,
                                            @Param("type") Account.Type type,
                                            @Param("status") Account.Status status);

    default List<Account> findActiveByMemberAndType(UUID memberId, Account.Type type) {
        return findByMemberTypeAndStatus(memberId, type, Account.Status.ACTIVE);
    }

    @Query("select a from Account a where a.institution.id = :institutionId and a.type = :type and a.status = :status")
    List<Account> findByInstitutionTypeAndStatus(@Param("institutionId") UUID institutionId,
                                                 @Param("type") Account.Type type,
                                                 @Param("status") Account.Status status);

    default List<Account> findOsusuAccountsOfInstitution(UUID institutionId) {
        return findByInstitutionTypeAndStatus(institutionId, Account.Type.OSUSU, Account.Status.ACTIVE);
    }

    Optional<Account> findByAccountNumber(String accountNumber);

    boolean existsByAccountNumber(String accountNumber);
}
