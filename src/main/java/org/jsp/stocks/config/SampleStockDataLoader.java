package org.jsp.stocks.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class SampleStockDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleStockDataLoader.class);

    private final StockRepository stockRepository;

    @Value("${app.bootstrap.sample-stocks:true}")
    private boolean bootstrapSampleStocks;

    @Value("${app.bootstrap.stock-file:data/bootstrap-stocks.csv}")
    private String bootstrapStockFile;

    public SampleStockDataLoader(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Override
    public void run(String... args) {
        if (!bootstrapSampleStocks) {
            return;
        }

        List<Stock> bootstrapStocks = loadBootstrapStocks();
        if (bootstrapStocks.isEmpty()) {
            return;
        }

        Set<String> existingTickers = stockRepository.findAll().stream()
                .map(Stock::getTicker)
                .collect(Collectors.toSet());

        List<Stock> missingStocks = bootstrapStocks.stream()
                .filter(stock -> !existingTickers.contains(stock.getTicker()))
                .toList();

        if (missingStocks.isEmpty()) {
            return;
        }

        stockRepository.saveAll(missingStocks);
        log.info("Seeded {} missing stocks from {}", missingStocks.size(), bootstrapStockFile);
    }

    private List<Stock> loadBootstrapStocks() {
        ClassPathResource resource = new ClassPathResource(bootstrapStockFile);
        if (!resource.exists()) {
            log.warn("Bootstrap stock file {} was not found", bootstrapStockFile);
            return List.of();
        }

        List<Stock> stocks = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty() || trimmedLine.startsWith("#") || trimmedLine.startsWith("ticker,")) {
                    continue;
                }

                String[] values = trimmedLine.split(",", 2);
                if (values.length < 2) {
                    continue;
                }

                stocks.add(createStock(values[0].trim(), values[1].trim()));
            }
        } catch (IOException ex) {
            log.warn("Unable to load bootstrap stocks from {}: {}", bootstrapStockFile, ex.getMessage());
            return List.of();
        }

        return stocks;
    }

    private Stock createStock(String ticker, String companyName) {
        int seed = Math.floorMod((ticker + "|" + companyName).hashCode(), 100_000);
        double price = 500 + (seed % 75_000);
        double changes = ((seed % 1_401) - 700) / 100.0;
        double quantity = 100 + (seed % 9_000);

        Stock stock = new Stock();
        stock.setTicker(ticker);
        stock.setCompanyName(companyName);
        stock.setPrice(price);
        stock.setChanges(changes);
        stock.setQuantity(quantity);
        return stock;
    }
}
