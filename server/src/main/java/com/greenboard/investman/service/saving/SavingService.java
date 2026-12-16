package com.greenboard.investman.service.saving;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.saving.Saving;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.saving.SavingRepository;
import com.greenboard.investman.vo.saving.SavingRequestVO;
import com.greenboard.investman.vo.saving.SavingVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Saving accounts: EPF, PPF, FD, savings account and the other SAVING categories. */
@Service
public class SavingService {

    private final SavingRepository savingRepository;
    private final FinancialCategoryRepository categoryRepository;

    public SavingService(SavingRepository savingRepository, FinancialCategoryRepository categoryRepository) {
        this.savingRepository = savingRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<SavingVO> getSavings() {
        return savingRepository.findAllByOrderBySavingDateDesc().stream().map(SavingService::toVO).toList();
    }

    @Transactional(readOnly = true)
    public SavingVO getSaving(String id) {
        return toVO(find(id));
    }

    @Transactional
    public SavingVO createSaving(SavingRequestVO request) {
        return toVO(savingRepository.save(apply(new Saving(), request)));
    }

    @Transactional
    public SavingVO updateSaving(String id, SavingRequestVO request) {
        return toVO(savingRepository.save(apply(find(id), request)));
    }

    @Transactional
    public void deleteSaving(String id) {
        savingRepository.delete(find(id));
    }

    private Saving find(String id) {
        return savingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saving not found: " + id));
    }

    private Saving apply(Saving saving, SavingRequestVO request) {
        FinancialCategory category = categoryRepository.findById(request.categoryCode())
                .filter(c -> c.getDomain() == DomainType.SAVING)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "categoryCode must be a saving category: " + request.categoryCode()));
        saving.setName(request.name().trim());
        saving.setCategory(category);
        saving.setAmount(request.amount());
        saving.setInterestRate(request.interestRate());
        saving.setSavingDate(request.savingDate());
        saving.setMaturityDate(request.maturityDate());
        saving.setRemarks(request.remarks());
        saving.setTags(request.tags());
        return saving;
    }

    private static SavingVO toVO(Saving s) {
        return new SavingVO(s.getId(), s.getName(), s.getCategory().getCode(), s.getCategory().getName(), s.getAmount(),
                s.getInterestRate(), s.getSavingDate(), s.getMaturityDate(), s.getRemarks(), s.getTags());
    }
}
