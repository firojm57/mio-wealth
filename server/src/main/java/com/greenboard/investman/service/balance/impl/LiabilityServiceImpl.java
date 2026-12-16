package com.greenboard.investman.service.balance.impl;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.liability.Liability;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.liability.LiabilityRepository;
import com.greenboard.investman.service.balance.LiabilityService;
import com.greenboard.investman.vo.balance.LiabilityItemVO;
import com.greenboard.investman.vo.balance.LiabilityRequestVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class LiabilityServiceImpl implements LiabilityService {

    private final LiabilityRepository liabilityRepository;
    private final FinancialCategoryRepository categoryRepository;

    public LiabilityServiceImpl(LiabilityRepository liabilityRepository,
                                FinancialCategoryRepository categoryRepository) {
        this.liabilityRepository = liabilityRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LiabilityItemVO> getLiabilities() {
        return liabilityRepository.findAllByOrderByCreatedAtDesc().stream().map(LiabilityServiceImpl::toVO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LiabilityItemVO getLiability(String id) {
        return toVO(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculateTotalLiabilities() {
        return liabilityRepository.findAll().stream().map(Liability::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional
    public LiabilityItemVO createLiability(LiabilityRequestVO request) {
        Liability liability = new Liability();
        liability.setCreatedAt(LocalDateTime.now());
        return toVO(liabilityRepository.save(apply(liability, request)));
    }

    @Override
    @Transactional
    public LiabilityItemVO updateLiability(String id, LiabilityRequestVO request) {
        return toVO(liabilityRepository.save(apply(find(id), request)));
    }

    @Override
    @Transactional
    public void deleteLiability(String id) {
        liabilityRepository.delete(find(id));
    }

    private Liability find(String id) {
        return liabilityRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Debt not found: " + id));
    }

    private Liability apply(Liability liability, LiabilityRequestVO request) {
        FinancialCategory category = categoryRepository.findById(request.getCategoryCode())
                .filter(c -> c.getDomain() == DomainType.LIABILITY)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "categoryCode must be a debt category: " + request.getCategoryCode()));
        liability.setName(request.getName().trim());
        liability.setCategory(category);
        liability.setAmount(request.getAmount());
        liability.setInterestRate(request.getInterestRate());
        liability.setRemarks(request.getRemarks());
        liability.setTags(request.getTags());
        return liability;
    }

    private static LiabilityItemVO toVO(Liability liability) {
        return LiabilityItemVO.builder()
                .id(liability.getId())
                .name(liability.getName())
                .domain("LIABILITY")
                .categoryCode(liability.getCategory().getCode())
                .categoryName(liability.getCategory().getName())
                .amount(liability.getAmount())
                .interestRate(liability.getInterestRate())
                .remarks(liability.getRemarks())
                .tags(liability.getTags())
                .createdAt(liability.getCreatedAt())
                .build();
    }
}
