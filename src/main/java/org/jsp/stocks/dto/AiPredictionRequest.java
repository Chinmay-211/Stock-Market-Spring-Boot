package org.jsp.stocks.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiPredictionRequest {

    private String symbol;
    private Integer days;

    @JsonProperty("current_price")
    private Double currentPrice;

    private List<PredictionHistoryPoint> history;
}
