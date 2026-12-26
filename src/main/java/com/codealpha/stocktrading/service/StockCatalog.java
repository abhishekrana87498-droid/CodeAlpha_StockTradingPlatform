package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.util.Money;

import java.util.ArrayList;
import java.util.List;

/**
 * The stocks available for trading. Names are real companies, but every price here is only a
 * <b>simulated starting value</b> that {@link MarketService} moves around; this is a learning
 * project, not market data.
 */
final class StockCatalog {

    private StockCatalog() {
    }

    /** More than 50 stocks from 10 sectors. */
    static List<Stock> defaultStocks() {
        List<Stock> list = new ArrayList<>();
        add(list, "TCS", "Tata Consultancy Services", "IT", "3900.00", 0.0018);
        add(list, "INFY", "Infosys", "IT", "1550.00", 0.0020);
        add(list, "WIPRO", "Wipro", "IT", "480.00", 0.0022);
        add(list, "HCLTECH", "HCL Technologies", "IT", "1650.00", 0.0021);
        add(list, "TECHM", "Tech Mahindra", "IT", "1520.00", 0.0024);
        add(list, "LTIM", "LTIMindtree", "IT", "5400.00", 0.0025);
        add(list, "PERSISTENT", "Persistent Systems", "IT", "5200.00", 0.0028);
        add(list, "COFORGE", "Coforge", "IT", "6300.00", 0.0029);
        add(list, "MPHASIS", "Mphasis", "IT", "2800.00", 0.0026);
        add(list, "HDFCBANK", "HDFC Bank", "Banking", "1650.00", 0.0016);
        add(list, "ICICIBANK", "ICICI Bank", "Banking", "1180.00", 0.0018);
        add(list, "SBIN", "State Bank of India", "Banking", "780.00", 0.0025);
        add(list, "KOTAKBANK", "Kotak Mahindra Bank", "Banking", "1800.00", 0.0017);
        add(list, "AXISBANK", "Axis Bank", "Banking", "1100.00", 0.0021);
        add(list, "INDUSINDBK", "IndusInd Bank", "Banking", "1000.00", 0.0027);
        add(list, "BANKBARODA", "Bank of Baroda", "Banking", "245.00", 0.0027);
        add(list, "PNB", "Punjab National Bank", "Banking", "105.00", 0.0030);
        add(list, "IDFCFIRSTB", "IDFC First Bank", "Banking", "70.00", 0.0032);
        add(list, "FEDERALBNK", "Federal Bank", "Banking", "190.00", 0.0024);
        add(list, "AUBANK", "AU Small Finance Bank", "Banking", "650.00", 0.0027);
        add(list, "BAJFINANCE", "Bajaj Finance", "Finance", "6900.00", 0.0023);
        add(list, "BAJAJFINSV", "Bajaj Finserv", "Finance", "1650.00", 0.0022);
        add(list, "SBILIFE", "SBI Life Insurance", "Finance", "1450.00", 0.0019);
        add(list, "HDFCLIFE", "HDFC Life Insurance", "Finance", "640.00", 0.0020);
        add(list, "ICICIPRULI", "ICICI Prudential Life", "Finance", "620.00", 0.0022);
        add(list, "SHRIRAMFIN", "Shriram Finance", "Finance", "2800.00", 0.0026);
        add(list, "CHOLAFIN", "Cholamandalam Finance", "Finance", "1300.00", 0.0026);
        add(list, "LICI", "Life Insurance Corporation", "Finance", "950.00", 0.0021);
        add(list, "RELIANCE", "Reliance Industries", "Energy", "2850.00", 0.0022);
        add(list, "ONGC", "Oil and Natural Gas Corp", "Energy", "260.00", 0.0023);
        add(list, "NTPC", "NTPC", "Energy", "350.00", 0.0020);
        add(list, "POWERGRID", "Power Grid Corporation", "Energy", "310.00", 0.0017);
        add(list, "COALINDIA", "Coal India", "Energy", "430.00", 0.0021);
        add(list, "BPCL", "Bharat Petroleum", "Energy", "310.00", 0.0024);
        add(list, "IOC", "Indian Oil Corporation", "Energy", "140.00", 0.0024);
        add(list, "GAIL", "GAIL India", "Energy", "190.00", 0.0022);
        add(list, "ADANIGREEN", "Adani Green Energy", "Energy", "1700.00", 0.0035);
        add(list, "ADANIENT", "Adani Enterprises", "Energy", "2400.00", 0.0034);
        add(list, "ITC", "ITC Limited", "FMCG", "430.00", 0.0015);
        add(list, "HINDUNILVR", "Hindustan Unilever", "FMCG", "2400.00", 0.0014);
        add(list, "NESTLEIND", "Nestle India", "FMCG", "2300.00", 0.0014);
        add(list, "BRITANNIA", "Britannia Industries", "FMCG", "5000.00", 0.0016);
        add(list, "DABUR", "Dabur India", "FMCG", "520.00", 0.0017);
        add(list, "TATACONSUM", "Tata Consumer Products", "FMCG", "1050.00", 0.0019);
        add(list, "MARICO", "Marico", "FMCG", "640.00", 0.0017);
        add(list, "GODREJCP", "Godrej Consumer Products", "FMCG", "1200.00", 0.0019);
        add(list, "TATAMOTORS", "Tata Motors", "Automobile", "950.00", 0.0030);
        add(list, "MARUTI", "Maruti Suzuki", "Automobile", "11500.00", 0.0018);
        add(list, "MAHINDRA", "Mahindra and Mahindra", "Automobile", "2900.00", 0.0023);
        add(list, "EICHERMOT", "Eicher Motors", "Automobile", "4800.00", 0.0021);
        add(list, "HEROMOTOCO", "Hero MotoCorp", "Automobile", "4500.00", 0.0020);
        add(list, "TVSMOTOR", "TVS Motor Company", "Automobile", "2400.00", 0.0024);
        add(list, "ASHOKLEY", "Ashok Leyland", "Automobile", "220.00", 0.0027);
        add(list, "SUNPHARMA", "Sun Pharmaceutical", "Pharma", "1750.00", 0.0018);
        add(list, "DRREDDY", "Dr Reddys Laboratories", "Pharma", "1250.00", 0.0017);
        add(list, "CIPLA", "Cipla", "Pharma", "1500.00", 0.0017);
        add(list, "DIVISLAB", "Divis Laboratories", "Pharma", "5200.00", 0.0021);
        add(list, "LUPIN", "Lupin", "Pharma", "2100.00", 0.0023);
        add(list, "APOLLOHOSP", "Apollo Hospitals", "Pharma", "6800.00", 0.0020);
        add(list, "TATASTEEL", "Tata Steel", "Metals", "150.00", 0.0028);
        add(list, "JSWSTEEL", "JSW Steel", "Metals", "920.00", 0.0026);
        add(list, "HINDALCO", "Hindalco Industries", "Metals", "640.00", 0.0026);
        add(list, "VEDL", "Vedanta", "Metals", "440.00", 0.0030);
        add(list, "LT", "Larsen and Toubro", "Infrastructure", "3600.00", 0.0021);
        add(list, "ULTRACEMCO", "UltraTech Cement", "Infrastructure", "10500.00", 0.0017);
        add(list, "GRASIM", "Grasim Industries", "Infrastructure", "2500.00", 0.0019);
        add(list, "AMBUJACEM", "Ambuja Cements", "Infrastructure", "570.00", 0.0021);
        add(list, "DLF", "DLF", "Infrastructure", "800.00", 0.0028);
        add(list, "ADANIPORTS", "Adani Ports", "Infrastructure", "1300.00", 0.0027);
        add(list, "BHARTIARTL", "Bharti Airtel", "Telecom", "1520.00", 0.0019);
        add(list, "TITAN", "Titan Company", "Consumer", "3400.00", 0.0019);
        add(list, "ASIANPAINT", "Asian Paints", "Consumer", "2900.00", 0.0017);
        add(list, "PIDILITIND", "Pidilite Industries", "Consumer", "3000.00", 0.0016);
        add(list, "TRENT", "Trent", "Consumer", "6500.00", 0.0027);
        add(list, "DMART", "Avenue Supermarts", "Consumer", "4000.00", 0.0021);
        add(list, "ZOMATO", "Zomato", "Consumer", "260.00", 0.0034);
        return list;
    }

    private static void add(List<Stock> list, String symbol, String name, String sector, String price,
                            double volatility) {
        list.add(new Stock(symbol, name, sector, Money.of(price), volatility));
    }
}
