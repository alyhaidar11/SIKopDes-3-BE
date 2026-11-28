package apap.ti._6.sikopdes2406425805be.services;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;

final class SpecificationTestSupport {

    private SpecificationTestSupport() {
    }

    static <T> void evaluate(Specification<T> specification) {
        Root<T> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaQuery<T> query = mock(CriteriaQuery.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class, RETURNS_DEEP_STUBS);
        specification.toPredicate(root, query, criteriaBuilder);
    }
}
