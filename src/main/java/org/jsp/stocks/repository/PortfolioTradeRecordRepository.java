package org.jsp.stocks.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.jsp.stocks.dto.PortfolioTradeRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioTradeRecordRepository extends JpaRepository<PortfolioTradeRecord, Integer> {

	List<PortfolioTradeRecord> findByUserIdOrderByTradeTimeDesc(int userId);

	List<PortfolioTradeRecord> findByUserIdAndTradeTimeAfterOrderByTradeTimeDesc(int userId, LocalDateTime tradeTime);
}
