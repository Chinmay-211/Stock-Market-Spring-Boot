package org.jsp.stocks.dto;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class PortfolioTradeRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int id;

	private int userId;
	private String ticker;
	private double quantity;
	private double buyPrice;
	private double sellPrice;
	private double grossProceeds;
	private double platformFee;
	private double realizedGainLoss;
	private LocalDateTime tradeTime;
}
