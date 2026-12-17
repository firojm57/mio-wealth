package com.greenboard.investman.service.investment;

import com.greenboard.investman.vo.investment.InvestmentRequestVO;
import com.greenboard.investman.vo.investment.HoldingVO;
import com.greenboard.investman.vo.investment.MarkSoldRequestVO;

import com.greenboard.investman.vo.investment.InvestmentSummaryVO;
import com.greenboard.investman.vo.investment.UpdatePercentageRequestVO;

import java.util.List;

public interface InvestmentService {
    List<HoldingVO> getInvestments();
    HoldingVO getInvestmentById(String id);
    HoldingVO createInvestment(InvestmentRequestVO request);
    HoldingVO updateInvestment(String id, InvestmentRequestVO request);
    void deleteInvestment(String id);
    HoldingVO markAsSold(String id, MarkSoldRequestVO request);
    HoldingVO updateCurrentPercentage(String id, UpdatePercentageRequestVO request);
    InvestmentSummaryVO getInvestmentSummary();
}
