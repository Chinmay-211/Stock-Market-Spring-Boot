package org.jsp.stocks.service.implementation;

import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jsp.stocks.dto.PortfolioHoldingResponse;
import org.jsp.stocks.dto.PortfolioSummaryResponse;
import org.jsp.stocks.dto.PortfolioTradeRecord;
import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.dto.UserStocksTransaction;
import org.jsp.stocks.repository.PortfolioTradeRecordRepository;
import org.jsp.stocks.repository.StockRepository;
import org.jsp.stocks.repository.UserRepository;
import org.jsp.stocks.service.PortfolioAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PortfolioAnalyticsServiceImpl implements PortfolioAnalyticsService {

	private final DecimalFormat format = new DecimalFormat("#0.00");

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PortfolioTradeRecordRepository portfolioTradeRecordRepository;

	@Override
	public PortfolioSummaryResponse buildSummary(User user) {
		User currentUser = userRepository.findById(user.getId()).orElse(user);
		List<PortfolioTradeRecord> completedTrades = portfolioTradeRecordRepository
				.findByUserIdOrderByTradeTimeDesc(currentUser.getId());
		Map<String, HoldingAccumulator> groupedHoldings = groupTransactionsByTicker(currentUser.getTransactions());
		List<PortfolioHoldingResponse> holdings = new ArrayList<>();
		double investedAmount = 0;
		double currentValue = 0;

		for (HoldingAccumulator holdingAccumulator : groupedHoldings.values()) {
			Optional<Stock> stockOptional = stockRepository.findById(holdingAccumulator.ticker);
			if (stockOptional.isEmpty()) {
				continue;
			}

			Stock stock = stockOptional.get();
			double holdingInvested = holdingAccumulator.investedAmount;
			double holdingCurrentValue = stock.getPrice() * holdingAccumulator.quantity;
			double gainLoss = holdingCurrentValue - holdingInvested;

			investedAmount += holdingInvested;
			currentValue += holdingCurrentValue;

			holdings.add(PortfolioHoldingResponse.builder()
					.ticker(stock.getTicker())
					.companyName(stock.getCompanyName())
					.quantity(formatNumber(holdingAccumulator.quantity))
					.averageBuyPrice(formatNumber(holdingAccumulator.averageBuyPrice()))
					.currentPrice(formatNumber(stock.getPrice()))
					.investedAmount(formatNumber(holdingInvested))
					.currentValue(formatNumber(holdingCurrentValue))
					.unrealizedGainLoss(formatNumber(gainLoss))
					.unrealizedGainLossPercent(calculatePercent(gainLoss, holdingInvested))
					.build());
		}

		holdings.sort(Comparator.comparingDouble(PortfolioHoldingResponse::getCurrentValue).reversed());
		for (PortfolioHoldingResponse holding : holdings) {
			holding.setAllocationPercent(calculatePercent(holding.getCurrentValue(), currentValue));
		}

		double gainLoss = currentValue - investedAmount;
		double realizedGainLoss = completedTrades.stream()
				.mapToDouble(PortfolioTradeRecord::getRealizedGainLoss)
				.sum();
		List<PortfolioTradeRecord> recentTrades = filterTradesSince(completedTrades, LocalDateTime.now().minusDays(30));
		double realizedGainLoss30Days = recentTrades.stream()
				.mapToDouble(PortfolioTradeRecord::getRealizedGainLoss)
				.sum();
		int winningTradesCount = (int) completedTrades.stream()
				.filter(trade -> trade.getRealizedGainLoss() > 0)
				.count();
		int losingTradesCount = (int) completedTrades.stream()
				.filter(trade -> trade.getRealizedGainLoss() < 0)
				.count();
		double walletBalance = formatNumber(currentUser.getAmount());
		double totalNetWorth = formatNumber(currentValue + walletBalance);
		double cashAllocationPercent = calculatePercent(walletBalance, totalNetWorth);
		double concentrationPercent = calculateConcentrationPercent(holdings);
		String concentrationTicker = resolveConcentrationTicker(holdings);
		int diversificationScore = calculateDiversificationScore(holdings, concentrationPercent);
		String riskLevel = determineRiskLevel(holdings, diversificationScore, cashAllocationPercent);
		PortfolioHoldingResponse bestHolding = resolveBestHolding(holdings);
		PortfolioHoldingResponse weakestHolding = resolveWeakestHolding(holdings);
		return PortfolioSummaryResponse.builder()
				.userId(currentUser.getId())
				.userName(currentUser.getName())
				.walletBalance(walletBalance)
				.investedAmount(formatNumber(investedAmount))
				.currentValue(formatNumber(currentValue))
				.totalNetWorth(totalNetWorth)
				.unrealizedGainLoss(formatNumber(gainLoss))
				.unrealizedGainLossPercent(calculatePercent(gainLoss, investedAmount))
				.realizedGainLoss(formatNumber(realizedGainLoss))
				.realizedGainLoss30Days(formatNumber(realizedGainLoss30Days))
				.totalGainLoss(formatNumber(gainLoss + realizedGainLoss))
				.completedTradesCount(completedTrades.size())
				.winningTradesCount(winningTradesCount)
				.losingTradesCount(losingTradesCount)
				.winRatePercent(calculatePercent(winningTradesCount, completedTrades.size()))
				.cashAllocationPercent(cashAllocationPercent)
				.concentrationPercent(concentrationPercent)
				.diversificationScore(diversificationScore)
				.holdingsCount(holdings.size())
				.riskLevel(riskLevel)
				.concentrationTicker(concentrationTicker)
				.riskMessage(buildRiskMessage(riskLevel, holdings.size(), concentrationTicker, concentrationPercent,
						cashAllocationPercent))
				.allocationAdvice(buildAllocationAdvice(holdings.size(), concentrationTicker, concentrationPercent,
						cashAllocationPercent))
				.bestHoldingTicker(bestHolding != null ? bestHolding.getTicker() : null)
				.bestHoldingGainLossPercent(bestHolding != null ? bestHolding.getUnrealizedGainLossPercent() : 0)
				.weakestHoldingTicker(weakestHolding != null ? weakestHolding.getTicker() : null)
				.weakestHoldingGainLossPercent(weakestHolding != null ? weakestHolding.getUnrealizedGainLossPercent() : 0)
				.riskWarnings(buildRiskWarnings(holdings, concentrationTicker, concentrationPercent, cashAllocationPercent))
				.holdings(holdings)
				.build();
	}

	@Override
	public List<PortfolioTradeRecord> getCompletedTrades(User user) {
		User currentUser = userRepository.findById(user.getId()).orElse(user);
		return portfolioTradeRecordRepository.findByUserIdOrderByTradeTimeDesc(currentUser.getId());
	}

	@Override
	public List<PortfolioTradeRecord> getCompletedTrades(User user, int days) {
		User currentUser = userRepository.findById(user.getId()).orElse(user);
		if (days < 1) {
			return portfolioTradeRecordRepository.findByUserIdOrderByTradeTimeDesc(currentUser.getId());
		}

		LocalDateTime since = LocalDateTime.now().minusDays(Math.min(days, 3650));
		return portfolioTradeRecordRepository.findByUserIdAndTradeTimeAfterOrderByTradeTimeDesc(currentUser.getId(), since);
	}

	private List<PortfolioTradeRecord> filterTradesSince(List<PortfolioTradeRecord> trades, LocalDateTime since) {
		return trades.stream()
				.filter(trade -> trade.getTradeTime() != null)
				.filter(trade -> trade.getTradeTime().isAfter(since))
				.toList();
	}

	private Map<String, HoldingAccumulator> groupTransactionsByTicker(List<UserStocksTransaction> transactions) {
		Map<String, HoldingAccumulator> holdings = new LinkedHashMap<>();
		for (UserStocksTransaction transaction : transactions) {
			if (transaction.getStock_ticker() == null || transaction.getQuantity() <= 0) {
				continue;
			}

			String ticker = transaction.getStock_ticker().trim().toUpperCase();
			HoldingAccumulator holding = holdings.computeIfAbsent(ticker, HoldingAccumulator::new);
			holding.add(transaction);
		}
		return holdings;
	}

	private String determineRiskLevel(List<PortfolioHoldingResponse> holdings, int diversificationScore,
			double cashAllocationPercent) {
		if (holdings.isEmpty()) {
			return "NONE";
		}
		if (diversificationScore < 45) {
			return "HIGH";
		}
		if (cashAllocationPercent > 70) {
			return "CONSERVATIVE";
		}
		if (diversificationScore < 70) {
			return "MEDIUM";
		}
		return "BALANCED";
	}

	private double calculateConcentrationPercent(List<PortfolioHoldingResponse> holdings) {
		return holdings.stream()
				.mapToDouble(PortfolioHoldingResponse::getAllocationPercent)
				.max()
				.orElse(0);
	}

	private String resolveConcentrationTicker(List<PortfolioHoldingResponse> holdings) {
		return holdings.stream()
				.max(Comparator.comparingDouble(PortfolioHoldingResponse::getAllocationPercent))
				.map(PortfolioHoldingResponse::getTicker)
				.orElse(null);
	}

	private PortfolioHoldingResponse resolveBestHolding(List<PortfolioHoldingResponse> holdings) {
		return holdings.stream()
				.max(Comparator.comparingDouble(PortfolioHoldingResponse::getUnrealizedGainLossPercent))
				.orElse(null);
	}

	private PortfolioHoldingResponse resolveWeakestHolding(List<PortfolioHoldingResponse> holdings) {
		return holdings.stream()
				.min(Comparator.comparingDouble(PortfolioHoldingResponse::getUnrealizedGainLossPercent))
				.orElse(null);
	}

	private int calculateDiversificationScore(List<PortfolioHoldingResponse> holdings, double concentrationPercent) {
		if (holdings.isEmpty()) {
			return 0;
		}

		double holdingsScore = Math.min(60, holdings.size() * 15);
		double concentrationScore = Math.max(0, 40 - Math.max(0, concentrationPercent - 25));
		return (int) Math.round(Math.min(100, holdingsScore + concentrationScore));
	}

	private String buildRiskMessage(String riskLevel, int holdingsCount, String concentrationTicker,
			double concentrationPercent, double cashAllocationPercent) {
		if ("NONE".equals(riskLevel)) {
			return "No holdings yet; portfolio risk will appear after your first investment.";
		}
		if ("HIGH".equals(riskLevel)) {
			return "High concentration risk: " + concentrationTicker + " is "
					+ concentrationPercent + "% of invested value across " + holdingsCount + " holdings.";
		}
		if ("CONSERVATIVE".equals(riskLevel)) {
			return "Most net worth is still in cash (" + cashAllocationPercent
					+ "%); portfolio market risk is currently limited.";
		}
		if ("MEDIUM".equals(riskLevel)) {
			return "Moderate concentration: largest holding is " + concentrationPercent
					+ "% of invested value.";
		}
		return "Balanced allocation across " + holdingsCount + " holdings with no single holding above "
				+ concentrationPercent + "%.";
	}

	private String buildAllocationAdvice(int holdingsCount, String concentrationTicker, double concentrationPercent,
			double cashAllocationPercent) {
		if (holdingsCount == 0) {
			return "Build the first position from the stock catalog, then add watchlist names before increasing size.";
		}
		if (holdingsCount < 3) {
			return "Add at least " + (3 - holdingsCount)
					+ " more holdings from different sectors to improve diversification.";
		}
		if (concentrationPercent > 45) {
			return "Trim or balance " + concentrationTicker
					+ " before adding more exposure; it dominates the invested portfolio.";
		}
		if (cashAllocationPercent < 5) {
			return "Keep a small cash buffer for fees, averaging opportunities, and sudden market moves.";
		}
		if (cashAllocationPercent > 70) {
			return "Most net worth is idle in cash; consider staged deployment into high-score recommendations.";
		}
		return "Allocation is healthy; rebalance gradually when one holding moves above 35% of invested value.";
	}

	private List<String> buildRiskWarnings(List<PortfolioHoldingResponse> holdings, String concentrationTicker,
			double concentrationPercent, double cashAllocationPercent) {
		List<String> warnings = new ArrayList<>();
		if (holdings.isEmpty()) {
			warnings.add("No holdings yet, so portfolio risk cannot be measured.");
			return warnings;
		}
		if (holdings.size() < 3) {
			warnings.add("Low diversification: fewer than 3 active holdings.");
		}
		if (concentrationPercent > 45) {
			warnings.add("Concentration risk: " + concentrationTicker + " is " + concentrationPercent
					+ "% of invested value.");
		}
		if (cashAllocationPercent < 5) {
			warnings.add("Low cash buffer: wallet balance is under 5% of net worth.");
		}
		if (cashAllocationPercent > 70) {
			warnings.add("High cash allocation: more than 70% of net worth is outside the market.");
		}
		return warnings;
	}

	private double calculatePercent(double value, double base) {
		if (base == 0) {
			return 0;
		}
		return formatNumber((value * 100) / base);
	}

	private double formatNumber(double number) {
		return Double.parseDouble(format.format(number));
	}

	private static class HoldingAccumulator {

		private final String ticker;
		private double quantity;
		private double investedAmount;

		private HoldingAccumulator(String ticker) {
			this.ticker = ticker;
		}

		private void add(UserStocksTransaction transaction) {
			quantity += transaction.getQuantity();
			investedAmount += transaction.getPrice() * transaction.getQuantity();
		}

		private double averageBuyPrice() {
			if (quantity == 0) {
				return 0;
			}
			return investedAmount / quantity;
		}
	}
}
