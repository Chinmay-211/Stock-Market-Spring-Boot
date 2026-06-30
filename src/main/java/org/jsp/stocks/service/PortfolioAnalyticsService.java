package org.jsp.stocks.service;

import java.util.List;

import org.jsp.stocks.dto.PortfolioSummaryResponse;
import org.jsp.stocks.dto.PortfolioTradeRecord;
import org.jsp.stocks.dto.User;

public interface PortfolioAnalyticsService {

	PortfolioSummaryResponse buildSummary(User user);

	List<PortfolioTradeRecord> getCompletedTrades(User user);

	List<PortfolioTradeRecord> getCompletedTrades(User user, int days);
}
