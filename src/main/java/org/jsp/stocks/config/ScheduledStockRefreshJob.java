package org.jsp.stocks.config;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.repository.StockRepository;
import org.jsp.stocks.service.implementation.StockServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScheduledStockRefreshJob {

    private static final Logger log = LoggerFactory.getLogger(ScheduledStockRefreshJob.class);

    private final StockRepository stockRepository;
    private final StockServiceImpl stockService;
    private final AtomicInteger nextStockIndex = new AtomicInteger();

    @Value("${app.stock-refresh.enabled:true}")
    private boolean stockRefreshEnabled;

    @Value("${app.stock-refresh.batch-size:1}")
    private int batchSize;

    public ScheduledStockRefreshJob(StockRepository stockRepository, StockServiceImpl stockService) {
        this.stockRepository = stockRepository;
        this.stockService = stockService;
    }

    @Scheduled(
            fixedDelayString = "${app.stock-refresh.interval-ms:3600000}",
            initialDelayString = "${app.stock-refresh.initial-delay-ms:120000}")
    public void refreshStocks() {
        if (!stockRefreshEnabled) {
            return;
        }

        List<Stock> stocks = stockRepository.findAll(Sort.by(Sort.Direction.ASC, "ticker"));
        if (stocks.isEmpty()) {
            return;
        }

        int safeBatchSize = Math.max(1, Math.min(batchSize, stocks.size()));
        int startIndex = Math.floorMod(nextStockIndex.getAndAdd(safeBatchSize), stocks.size());

        for (int i = 0; i < safeBatchSize; i++) {
            int currentIndex = (startIndex + i) % stocks.size();
            Stock stock = stocks.get(currentIndex);

            try {
                if (stockService.updateStockFromAPI(stock)) {
                    stockRepository.save(stock);
                    log.info("Refreshed stock {}", stock.getTicker());
                } else {
                    log.warn("Skipped refresh for {} because the market API returned no quote", stock.getTicker());
                }
            } catch (Exception ex) {
                log.warn("Unable to refresh stock {}: {}", stock.getTicker(), ex.getMessage());
            }
        }
    }
}
