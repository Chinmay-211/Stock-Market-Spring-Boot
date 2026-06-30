package org.jsp.stocks.service.implementation;

import java.text.DecimalFormat;
import java.util.Comparator;
import java.util.List;

import org.jsp.stocks.dto.DailyStockPrice;
import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.repository.DailyStockPriceRepository;
import org.jsp.stocks.repository.StockRepository;
import org.jsp.stocks.service.MarketIntelligenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class MarketIntelligenceServiceImpl implements MarketIntelligenceService {

	private final DecimalFormat format = new DecimalFormat("#0.00");

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private DailyStockPriceRepository dailyStockPriceRepository;

	@Override
	public List<StockRecommendationResponse> getTopMovers(int limit) {
		return stockRepository.findAll(Sort.by(Sort.Direction.ASC, "ticker")).stream()
				.sorted(Comparator.comparingDouble((Stock stock) -> Math.abs(stock.getChanges())).reversed())
				.limit(normalizeLimit(limit))
				.map(this::toInsight)
				.toList();
	}

	@Override
	public List<StockRecommendationResponse> getRecommendedStocks(int limit) {
		return stockRepository.findAll(Sort.by(Sort.Direction.ASC, "ticker")).stream()
				.map(this::toInsight)
				.sorted(Comparator.comparingDouble(StockRecommendationResponse::getScore).reversed())
				.limit(normalizeLimit(limit))
				.toList();
	}

	@Override
	public StockRecommendationResponse buildStockInsight(String ticker) {
		Stock stock = stockRepository.findById(ticker.toUpperCase())
				.orElseThrow(() -> new IllegalArgumentException("Stock not found for ticker: " + ticker));
		return toInsight(stock);
	}

	private StockRecommendationResponse toInsight(Stock stock) {
		double change = formatNumber(stock.getChanges());
		List<DailyStockPrice> history = dailyStockPriceRepository.findLastNDaysPrices(stock.getTicker(), 10);
		double trendScore = calculateRecentTrend(history);
		double volatility = calculateVolatility(history);
		double score = calculateScore(change, trendScore, volatility);
		String signal = resolveSignal(change, score);

		return StockRecommendationResponse.builder()
				.ticker(stock.getTicker())
				.companyName(stock.getCompanyName())
				.currentPrice(formatNumber(stock.getPrice()))
				.changePercent(change)
				.signal(signal)
				.score(formatNumber(score))
				.reason(buildReason(signal, change, trendScore, volatility, history.size()))
				.build();
	}

	private String resolveSignal(double change, double score) {
		if (score >= 70 && change >= 0) {
			return "BUY";
		}
		if (score >= 60) {
			return "WATCH";
		}
		if (score < 40) {
			return "AVOID";
		}
		return "HOLD";
	}

	private String buildReason(String signal, double change, double trendScore, double volatility, int historyCount) {
		if (historyCount < 2) {
			return "Limited history available; signal is based mostly on the latest " + change + "% move.";
		}
		if ("BUY".equals(signal)) {
			return "Positive momentum, " + trendScore + "% recent trend, and " + volatility + "% average volatility.";
		}
		if ("WATCH".equals(signal)) {
			return "Moderate setup with " + trendScore + "% recent trend; watch before committing capital.";
		}
		if ("AVOID".equals(signal)) {
			return "Weak setup due to " + change + "% latest move and " + volatility + "% average volatility.";
		}
		return "Balanced signal with " + trendScore + "% recent trend; monitor alongside portfolio allocation.";
	}

	private double calculateScore(double latestChange, double recentTrend, double volatility) {
		double score = 50 + (latestChange * 5) + (recentTrend * 2) - (volatility * 1.5);
		return Math.max(0, Math.min(100, score));
	}

	private double calculateRecentTrend(List<DailyStockPrice> history) {
		if (history.size() < 2) {
			return 0;
		}

		DailyStockPrice latest = history.get(0);
		DailyStockPrice oldest = history.get(history.size() - 1);
		if (!isUsablePrice(latest.getClose()) || !isUsablePrice(oldest.getClose())) {
			return 0;
		}

		return formatNumber(((latest.getClose() - oldest.getClose()) / oldest.getClose()) * 100);
	}

	private double calculateVolatility(List<DailyStockPrice> history) {
		if (history.isEmpty()) {
			return 0;
		}

		List<Double> changes = history.stream()
				.map(this::resolveDailyChange)
				.filter(value -> value != null)
				.map(Math::abs)
				.toList();
		if (changes.isEmpty()) {
			return 0;
		}

		double averageChange = changes.stream().mapToDouble(Double::doubleValue).average().orElse(0);
		return formatNumber(averageChange);
	}

	private Double resolveDailyChange(DailyStockPrice price) {
		if (price.getChangePercent() != null && Double.isFinite(price.getChangePercent())) {
			return price.getChangePercent();
		}
		if (isUsablePrice(price.getOpen()) && isUsablePrice(price.getClose())) {
			return ((price.getClose() - price.getOpen()) / price.getOpen()) * 100;
		}
		return null;
	}

	private boolean isUsablePrice(Double price) {
		return price != null && Double.isFinite(price) && price > 0;
	}

	private int normalizeLimit(int limit) {
		if (limit < 1) {
			return 5;
		}
		return Math.min(limit, 25);
	}

	private double formatNumber(double number) {
		return Double.parseDouble(format.format(number));
	}
}
