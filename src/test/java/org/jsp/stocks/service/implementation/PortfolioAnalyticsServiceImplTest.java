package org.jsp.stocks.service.implementation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.jsp.stocks.dto.PortfolioTradeRecord;
import org.jsp.stocks.dto.PortfolioHoldingResponse;
import org.jsp.stocks.dto.PortfolioSummaryResponse;
import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.dto.UserStocksTransaction;
import org.jsp.stocks.repository.PortfolioTradeRecordRepository;
import org.jsp.stocks.repository.StockRepository;
import org.jsp.stocks.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PortfolioAnalyticsServiceImplTest {

	@Test
	void buildSummaryAggregatesTransactionsByTicker() {
		User user = new User();
		user.setId(7);
		user.setName("Asha");
		user.setAmount(2500);
		user.getTransactions().add(transaction("TCS", 2, 100));
		user.getTransactions().add(transaction("tcs", 3, 130));

		Stock stock = new Stock();
		stock.setTicker("TCS");
		stock.setCompanyName("Tata Consultancy Services");
		stock.setPrice(150);

		UserRepository userRepository = mock(UserRepository.class);
		StockRepository stockRepository = mock(StockRepository.class);
		PortfolioTradeRecordRepository tradeRecordRepository = mock(PortfolioTradeRecordRepository.class);
		when(userRepository.findById(7)).thenReturn(Optional.of(user));
		when(stockRepository.findById("TCS")).thenReturn(Optional.of(stock));
		when(tradeRecordRepository.findByUserIdOrderByTradeTimeDesc(7)).thenReturn(
				java.util.List.of(tradeRecord(120, LocalDateTime.now().minusDays(3)),
						tradeRecord(-40, LocalDateTime.now().minusDays(45))));

		PortfolioAnalyticsServiceImpl service = new PortfolioAnalyticsServiceImpl();
		ReflectionTestUtils.setField(service, "userRepository", userRepository);
		ReflectionTestUtils.setField(service, "stockRepository", stockRepository);
		ReflectionTestUtils.setField(service, "portfolioTradeRecordRepository", tradeRecordRepository);

		PortfolioSummaryResponse summary = service.buildSummary(user);

		assertThat(summary.getHoldingsCount()).isEqualTo(1);
		assertThat(summary.getInvestedAmount()).isEqualTo(590);
		assertThat(summary.getCurrentValue()).isEqualTo(750);
		assertThat(summary.getTotalNetWorth()).isEqualTo(3250);
		assertThat(summary.getUnrealizedGainLoss()).isEqualTo(160);
		assertThat(summary.getUnrealizedGainLossPercent()).isEqualTo(27.12);
		assertThat(summary.getRealizedGainLoss()).isEqualTo(80);
		assertThat(summary.getRealizedGainLoss30Days()).isEqualTo(120);
		assertThat(summary.getTotalGainLoss()).isEqualTo(240);
		assertThat(summary.getCompletedTradesCount()).isEqualTo(2);
		assertThat(summary.getWinningTradesCount()).isEqualTo(1);
		assertThat(summary.getLosingTradesCount()).isEqualTo(1);
		assertThat(summary.getWinRatePercent()).isEqualTo(50);
		assertThat(summary.getCashAllocationPercent()).isEqualTo(76.92);
		assertThat(summary.getConcentrationPercent()).isEqualTo(100);
		assertThat(summary.getConcentrationTicker()).isEqualTo("TCS");
		assertThat(summary.getDiversificationScore()).isEqualTo(15);
		assertThat(summary.getRiskLevel()).isEqualTo("HIGH");
		assertThat(summary.getRiskMessage()).contains("High concentration risk");
		assertThat(summary.getAllocationAdvice()).contains("more holdings");
		assertThat(summary.getBestHoldingTicker()).isEqualTo("TCS");
		assertThat(summary.getBestHoldingGainLossPercent()).isEqualTo(27.12);
		assertThat(summary.getWeakestHoldingTicker()).isEqualTo("TCS");
		assertThat(summary.getWeakestHoldingGainLossPercent()).isEqualTo(27.12);
		assertThat(summary.getRiskWarnings())
				.contains("Low diversification: fewer than 3 active holdings.")
				.anyMatch(warning -> warning.contains("Concentration risk"));

		PortfolioHoldingResponse holding = summary.getHoldings().get(0);
		assertThat(holding.getTicker()).isEqualTo("TCS");
		assertThat(holding.getQuantity()).isEqualTo(5);
		assertThat(holding.getAverageBuyPrice()).isEqualTo(118);
		assertThat(holding.getAllocationPercent()).isEqualTo(100);
	}

	private UserStocksTransaction transaction(String ticker, double quantity, double price) {
		UserStocksTransaction transaction = new UserStocksTransaction();
		transaction.setStock_ticker(ticker);
		transaction.setQuantity(quantity);
		transaction.setPrice(price);
		return transaction;
	}

	private PortfolioTradeRecord tradeRecord(double realizedGainLoss, LocalDateTime tradeTime) {
		PortfolioTradeRecord tradeRecord = new PortfolioTradeRecord();
		tradeRecord.setRealizedGainLoss(realizedGainLoss);
		tradeRecord.setTradeTime(tradeTime);
		return tradeRecord;
	}
}
