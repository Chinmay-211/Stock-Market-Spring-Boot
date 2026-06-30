package org.jsp.stocks.controller;

import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.service.MarketIntelligenceService;
import org.jsp.stocks.service.PortfolioAnalyticsService;
import org.jsp.stocks.service.StockService;
import org.jsp.stocks.service.WatchlistService;
import org.jsp.stocks.service.ai.SentimentAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.razorpay.RazorpayException;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
public class StockController {

	@Autowired
	StockService service;

	@Autowired
	WatchlistService watchlistService;

	@Autowired
	MarketIntelligenceService marketIntelligenceService;

	@Autowired
	PortfolioAnalyticsService portfolioAnalyticsService;

	@Autowired
	SentimentAnalysisService sentimentAnalysisService;

	@GetMapping("/")
	public String loadMain(HttpSession session, Model model) {
		User user = (User) session.getAttribute("user");
		if (user != null) {
			model.addAttribute("portfolioSummary", portfolioAnalyticsService.buildSummary(user));
			model.addAttribute("watchlist", watchlistService.getWatchlist(user));
			model.addAttribute("recommendations", marketIntelligenceService.getRecommendedStocks(4));
			model.addAttribute("movers", marketIntelligenceService.getTopMovers(4));
			model.addAttribute("marketSentiment", sentimentAnalysisService.getMarketSentiment());
		}
		return "main.html";
	}

	@GetMapping("/register")
	public String loadRegister(User user, Model model) {
		return service.register(user, model);
	}

	@PostMapping("/register")
	public String register(@ModelAttribute @Valid User user, BindingResult result, HttpSession session) {
		return service.register(user, result, session);
	}

	@GetMapping("/otp/{id}")
	public String loadOtpPage(@PathVariable int id, Model model) {
		model.addAttribute("id", id);
		return "otp.html";
	}

	@PostMapping("/otp")
	public String verifyOtp(@RequestParam int id, @RequestParam int otp, HttpSession session) {
		return service.verifyOtp(id, otp, session);
	}

	@GetMapping("/login")
	public String loadLogin() {
		return "login.html";
	}

	@PostMapping("/login")
	public String login(@RequestParam String email, @RequestParam String password, HttpSession session) {
		return service.login(email, password, session);
	}

	@GetMapping("/logout")
	public String logout(HttpSession session) {
		return service.logout(session);
	}

	@GetMapping("/add-stock")
	public String loadAddStock(HttpSession session) {
		return service.addStock(session);
	}

	@PostMapping("/add-stock")
	public String addStock(HttpSession session, Stock stock) {
		return service.addStock(session, stock);
	}

	@GetMapping("/manage-stocks")
	public String manageStocks(HttpSession session, Model model) {
		return service.fetchStocks(session, model);
	}

	@GetMapping("/delete-stock/{ticker}")
	public String deleteStock(@PathVariable String ticker, HttpSession session) {
		return service.deleteStock(ticker, session);
	}

	@GetMapping("/view-stocks")
	public String viewStocks(HttpSession session, Model model, @RequestParam(required = false) String company) {
		return service.viewStocks(session, model, company);
	}

	@GetMapping("/wallet")
	public String viewWallet(HttpSession session, Model model) {
		return service.viewWallet(session, model);
	}

	@PostMapping("/wallet/{amount}")
	public String paymentSuccess(@PathVariable double amount, HttpSession session) {
		return service.paymentSuccess(amount, session);
	}

	@GetMapping("/recharge")
	public String rechargeWallet(@RequestParam double amount, HttpSession session, Model model)
			throws RazorpayException {
		return service.rechargeWallet(amount, session, model);
	}

	@GetMapping("/buy-stock/{ticker}")
	public String viewStock(@PathVariable String ticker, HttpSession session, Model model) {
		return service.viewStock(session, model, ticker);
	}

	@PostMapping("/buy-stock")
	public String buyStock(@RequestParam String ticker, @RequestParam double quantity, HttpSession session,
			Model model) {
		return service.buyStock(ticker, quantity, session, model);
	}

	@PostMapping("/confirm-buy")
	public String confirmPurchase(HttpSession session, @RequestParam String ticker, @RequestParam double price,
			@RequestParam double quantity) {
		return service.confirmPurchase(session, ticker, quantity, price);
	}

	@GetMapping("/overview")
	public String overView(HttpSession session, Model model) {
		return service.viewOverview(session, model);
	}
	
	@GetMapping("/portfolio")
	public String viewPortfolio(HttpSession session,Model model) {
		return service.viewPortfolio(session,model);
	}
	
	@GetMapping("/sell/{ticker}")
	public String viewSell(@PathVariable String ticker,HttpSession session,Model model) {
		return service.viewSell(ticker,session,model);
	}
	
	@PostMapping("/sell")
	public String sellShares(@RequestParam double quantity,@RequestParam String ticker,HttpSession session) {
		return service.sellStocks(quantity,ticker,session);
	}

	@GetMapping("/watchlist")
	public String viewWatchlist(HttpSession session, Model model) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			session.setAttribute("fail", "Invalid Session, Login First");
			return "redirect:/login";
		}
		model.addAttribute("watchlist", watchlistService.getWatchlist(user));
		return "watchlist.html";
	}

	@GetMapping("/watchlist/add/{ticker}")
	public String addToWatchlist(@PathVariable String ticker, HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			session.setAttribute("fail", "Invalid Session, Login First");
			return "redirect:/login";
		}
		try {
			watchlistService.addToWatchlist(user, ticker);
			session.setAttribute("pass", ticker.toUpperCase() + " added to watchlist");
		} catch (IllegalArgumentException ex) {
			session.setAttribute("fail", ex.getMessage());
		}
		return "redirect:/view-stocks";
	}

	@GetMapping("/watchlist/remove/{ticker}")
	public String removeFromWatchlist(@PathVariable String ticker, HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			session.setAttribute("fail", "Invalid Session, Login First");
			return "redirect:/login";
		}
		watchlistService.removeFromWatchlist(user, ticker);
		session.setAttribute("pass", ticker.toUpperCase() + " removed from watchlist");
		return "redirect:/watchlist";
	}

	@GetMapping("/recommendations")
	public String viewRecommendations(HttpSession session, Model model) {
		if (session.getAttribute("user") == null) {
			session.setAttribute("fail", "Invalid Session, Login First");
			return "redirect:/login";
		}
		model.addAttribute("recommendations", marketIntelligenceService.getRecommendedStocks(10));
		model.addAttribute("movers", marketIntelligenceService.getTopMovers(5));
		return "recommendations.html";
	}
}
