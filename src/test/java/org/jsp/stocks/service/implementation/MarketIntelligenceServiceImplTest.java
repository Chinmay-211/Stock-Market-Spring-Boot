package org.jsp.stocks.service.implementation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.jsp.stocks.dto.DailyStockPrice;
import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.repository.DailyStockPriceRepository;
import org.jsp.stocks.repository.StockRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MarketIntelligenceServiceImplTest {

	@Test
	void buildStockInsightBlendsLatestMoveTrendAndVolatility() {
		Stock stock = stock("INFY", "Infosys", 1500, 3.2);
		List<DailyStockPrice> history = List.of(
				dailyPrice("INFY", LocalDate.now(), 1480, 1500, 1.35),
				dailyPrice("INFY", LocalDate.now().minusDays(1), 1440, 1480, 2.78),
				dailyPrice("INFY", LocalDate.now().minusDays(2), 1400, 1440, 2.86));

		MarketIntelligenceServiceImpl service = serviceWith(stock, history);

		StockRecommendationResponse insight = service.buildStockInsight("infy");

		assertThat(insight.getTicker()).isEqualTo("INFY");
		assertThat(insight.getSignal()).isEqualTo("BUY");
		assertThat(insight.getScore()).isEqualTo(70.84);
		assertThat(insight.getReason()).contains("recent trend").contains("average volatility");
	}

	@Test
	void buildStockInsightFallsBackWhenHistoryIsMissing() {
		Stock stock = stock("TCS", "Tata Consultancy Services", 3900, -1.2);

		MarketIntelligenceServiceImpl service = serviceWith(stock, List.of());

		StockRecommendationResponse insight = service.buildStockInsight("TCS");

		assertThat(insight.getSignal()).isEqualTo("HOLD");
		assertThat(insight.getScore()).isEqualTo(44);
		assertThat(insight.getReason()).contains("Limited history");
	}

	private MarketIntelligenceServiceImpl serviceWith(Stock stock, List<DailyStockPrice> history) {
		StockRepository stockRepository = mock(StockRepository.class);
		DailyStockPriceRepository dailyStockPriceRepository = mock(DailyStockPriceRepository.class);
		when(stockRepository.findById(stock.getTicker())).thenReturn(Optional.of(stock));
		when(dailyStockPriceRepository.findLastNDaysPrices(stock.getTicker(), 10)).thenReturn(history);

		MarketIntelligenceServiceImpl service = new MarketIntelligenceServiceImpl();
		ReflectionTestUtils.setField(service, "stockRepository", stockRepository);
		ReflectionTestUtils.setField(service, "dailyStockPriceRepository", dailyStockPriceRepository);
		return service;
	}

	private Stock stock(String ticker, String companyName, double price, double change) {
		Stock stock = new Stock();
		stock.setTicker(ticker);
		stock.setCompanyName(companyName);
		stock.setPrice(price);
		stock.setChanges(change);
		return stock;
	}

	private DailyStockPrice dailyPrice(String symbol, LocalDate date, double open, double close, double changePercent) {
		DailyStockPrice price = new DailyStockPrice();
		price.setSymbol(symbol);
		price.setDate(date);
		price.setOpen(open);
		price.setClose(close);
		price.setChangePercent(changePercent);
		return price;
	}
}
