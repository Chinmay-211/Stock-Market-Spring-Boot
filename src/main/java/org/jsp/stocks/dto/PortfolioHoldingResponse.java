package org.jsp.stocks.dto;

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
public class PortfolioHoldingResponse {

	private String ticker;
	private String companyName;
	private double quantity;
	private double averageBuyPrice;
	private double currentPrice;
	private double investedAmount;
	private double currentValue;
	private double unrealizedGainLoss;
	private double unrealizedGainLossPercent;
	private double allocationPercent;
}
