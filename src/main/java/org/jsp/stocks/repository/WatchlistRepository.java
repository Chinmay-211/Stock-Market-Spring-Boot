package org.jsp.stocks.repository;

import java.util.List;
import java.util.Optional;

import org.jsp.stocks.dto.WatchlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Integer> {

	List<WatchlistItem> findByUserIdOrderByCreatedAtDesc(int userId);

	boolean existsByUserIdAndTicker(int userId, String ticker);

	Optional<WatchlistItem> findByUserIdAndTicker(int userId, String ticker);
}
