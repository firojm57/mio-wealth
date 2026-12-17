package com.greenboard.investman.repository.category;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Repository
public interface FinancialCategoryRepository extends JpaRepository<FinancialCategory, String> {
    List<FinancialCategory> findByDomain(DomainType domain);

    Optional<FinancialCategory> findByCodeAndDomain(String code, DomainType domain);

    /** The category with this code in this domain, or 400 when the code belongs elsewhere or does not exist. */
    default FinancialCategory require(String code, DomainType domain) {
        return findByCodeAndDomain(code, domain).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "categoryCode is not a valid " + domain.name().toLowerCase() + " category"));
    }
}
