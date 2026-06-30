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
public class StockRecommendationResponse {

	private String ticker;
	private String companyName;
	private double currentPrice;
	private double changePercent;
	private String signal;
	private double score;
	private String reason;
}
