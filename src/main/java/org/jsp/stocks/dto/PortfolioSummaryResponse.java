package org.jsp.stocks.dto;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortfolioSummaryResponse {

	private int userId;
	private String userName;
	private double walletBalance;
	private double investedAmount;
	private double currentValue;
	private double totalNetWorth;
	private double unrealizedGainLoss;
	private double unrealizedGainLossPercent;
	private double realizedGainLoss;
	private double realizedGainLoss30Days;
	private double totalGainLoss;
	private int completedTradesCount;
	private int winningTradesCount;
	private int losingTradesCount;
	private double winRatePercent;
	private double cashAllocationPercent;
	private double concentrationPercent;
	private int diversificationScore;
	private int holdingsCount;
	private String riskLevel;
	private String concentrationTicker;
	private String riskMessage;
	private String allocationAdvice;
	private String bestHoldingTicker;
	private double bestHoldingGainLossPercent;
	private String weakestHoldingTicker;
	private double weakestHoldingGainLossPercent;

	@Builder.Default
	private List<PortfolioHoldingResponse> holdings = new ArrayList<>();

	@Builder.Default
	private List<String> riskWarnings = new ArrayList<>();
}
