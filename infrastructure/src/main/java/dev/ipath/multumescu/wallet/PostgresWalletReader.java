package dev.ipath.multumescu.wallet;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PostgresWalletReader implements WalletReader {
    private static final int PAGE_SIZE = 20;
    @PersistenceContext
    private EntityManager entities;

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page read(UUID accountId, int page) {
        var balance = entities.createQuery("""
                SELECT coalesce(sum(cast(entry.amount AS BigDecimal)), 0)
                FROM WalletEntryEntity entry WHERE entry.accountId = :accountId
                """, BigDecimal.class).setParameter("accountId", accountId).getSingleResult().toBigIntegerExact();
        var pending = entities.createQuery("""
                SELECT coalesce(sum(cast(r.purchasePrice AS BigDecimal)), 0)
                FROM ReservationRequestEntity r JOIN ListingEntity l ON l.id = r.listingId
                WHERE l.ownerId = :account AND r.status = :accepted AND r.purchasePrice IS NOT NULL
                """, BigDecimal.class).setParameter("account", accountId)
                .setParameter("accepted", dev.ipath.multumescu.reservation.ReservationRequests.Status.ACCEPTED)
                .getSingleResult().toBigIntegerExact();
        long offset = (long) page * PAGE_SIZE;
        if (offset > Integer.MAX_VALUE) return new Page(balance, pending, java.util.List.of(), true);
        var entries = entities.createQuery("""
                SELECT entry FROM WalletEntryEntity entry WHERE entry.accountId = :accountId
                ORDER BY entry.createdAt DESC, entry.id DESC
                """, WalletEntryEntity.class).setParameter("accountId", accountId)
                .setFirstResult((int) offset).setMaxResults(PAGE_SIZE + 1).getResultList();
        return new Page(balance, pending, entries.stream().limit(PAGE_SIZE)
                .map(entry -> new Entry(entry.id, entry.amount, entry.createdAt, entry.operation, entry.referenceId, entry.listingId, entry.referenceTitle)).toList(),
                entries.size() <= PAGE_SIZE);
    }
}
