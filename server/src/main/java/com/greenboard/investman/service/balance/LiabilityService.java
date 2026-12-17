package com.greenboard.investman.service.balance;

import com.greenboard.investman.vo.balance.LiabilityItemVO;
import com.greenboard.investman.vo.balance.LiabilityRequestVO;

import java.math.BigDecimal;
import java.util.List;

public interface LiabilityService {
    List<LiabilityItemVO> getLiabilities();
    LiabilityItemVO getLiability(String id);
    BigDecimal calculateTotalLiabilities();
    LiabilityItemVO createLiability(LiabilityRequestVO request);
    LiabilityItemVO updateLiability(String id, LiabilityRequestVO request);
    void deleteLiability(String liabilityId);
}
