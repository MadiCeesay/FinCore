package com.woolu.account;

import com.woolu.common.ApiException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Takes row locks on accounts before their balances change. Uses refresh-with-lock so the balance is
 * re-read from the database after the lock is granted, even if the account was already loaded.
 * Several accounts are always locked in id order, so two opposite transfers can't deadlock.
 */
@Component
public class AccountLocker {

    private final EntityManager em;

    public AccountLocker(EntityManager em) {
        this.em = em;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Account lock(UUID accountId) {
        Account account = em.find(Account.class, accountId);
        if (account == null) {
            throw ApiException.notFound("Account");
        }
        em.refresh(account, LockModeType.PESSIMISTIC_WRITE);
        return account;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<UUID, Account> lockAll(UUID first, UUID second) {
        Map<UUID, Account> locked = new HashMap<>();
        UUID low = first.compareTo(second) <= 0 ? first : second;
        UUID high = low.equals(first) ? second : first;
        locked.put(low, lock(low));
        if (!high.equals(low)) {
            locked.put(high, lock(high));
        }
        return locked;
    }
}
