package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.domain.ListingQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

final class ListingFilters {
    private ListingFilters() {}

    static Specification<ListingEntity> notDelivered() {
        return (listing, query, builder) -> builder.isTrue(((HibernateCriteriaBuilder) builder).sql("""
                not exists (
                    select 1 from multumescu.reservation_request r
                    where r.listing_id = ? and r.status = 'DELIVERED'
                )
                """, Boolean.class, listing.get("id")));
    }

    static Specification<ListingEntity> matching(ListingQuery filters) {
        return (listing, query, builder) -> {
            var predicates = new ArrayList<Predicate>();
            if (filters.text() != null) {
                var pattern = fold(builder, builder.literal("%" + escapeLike(filters.text()) + "%"));
                predicates.add(builder.or(
                        builder.like(fold(builder, listing.get("title")), pattern, '!'),
                        builder.like(fold(builder, listing.get("description")), pattern, '!')));
            }
            if (filters.category() != null) {
                predicates.add(builder.equal(fold(builder, listing.get("category")),
                        fold(builder, builder.literal(filters.category()))));
            }
            if (filters.locality() != null) {
                predicates.add(builder.equal(fold(builder, listing.get("locality")),
                        fold(builder, builder.literal(filters.locality()))));
            }
            if (filters.condition() != null) {
                predicates.add(builder.equal(listing.get("condition"), filters.condition()));
            }
            if (filters.minPriceCredits() != null) {
                predicates.add(builder.ge(listing.get("priceCredits"), filters.minPriceCredits()));
            }
            if (filters.maxPriceCredits() != null) {
                predicates.add(builder.le(listing.get("priceCredits"), filters.maxPriceCredits()));
            }
            return predicates.isEmpty() ? null : builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Expression<String> fold(CriteriaBuilder builder, Expression<String> value) {
        return builder.lower(builder.function("public.unaccent", String.class, value));
    }

    private static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
