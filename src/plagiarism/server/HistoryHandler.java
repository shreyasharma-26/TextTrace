package plagiarism.server;

import java.io.IOException;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import plagiarism.db.DatabaseManager;
import plagiarism.db.HistoryDAO;

/**
 * Handles   /api/history
 *   GET     -> the shared comparison history (newest first) as JSON
 *   DELETE  -> clears the shared history
 *
 * The data comes from MySQL through HistoryDAO (JDBC).
 */
public class HistoryHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if (!DatabaseManager.isAvailable()) {
            HttpUtil.sendError(exchange, 503, "History is unavailable: the MySQL database is not connected.");
            return;
        }

        try {
            if (method.equals("GET") || method.equals("HEAD")) {
                List<HistoryDAO.Entry> rows = HistoryDAO.findRecent();
                HttpUtil.sendJson(exchange, 200, toJson(rows));
            } else if (method.equals("DELETE")) {
                HistoryDAO.deleteAll();
                HttpUtil.sendJson(exchange, 200, "{\"deleted\":true}");
            } else {
                HttpUtil.sendError(exchange, 405, "Use GET or DELETE for /api/history");
            }
        } catch (Exception e) {
            HttpUtil.sendError(exchange, 500, "Database error: " + e.getMessage());
            System.out.println("[history] FAILED: " + e);
        }
    }

    private static String toJson(List<HistoryDAO.Entry> rows) {
        StringBuilder json = new StringBuilder("{\"rows\":[");
        for (int i = 0; i < rows.size(); i++) {
            HistoryDAO.Entry r = rows.get(i);
            if (i > 0) json.append(",");
            json.append("{\"date\":").append(JsonBuilder.quote(r.date))
                .append(",\"reportName\":").append(JsonBuilder.quote(r.reportName))
                .append(",\"documentCount\":").append(r.documentCount)
                .append(",\"documentNames\":").append(JsonBuilder.quote(r.documentNames))
                .append(",\"mostSimilarPair\":").append(JsonBuilder.quote(r.mostSimilarPair))
                .append(",\"highestSimilarity\":").append(String.format(java.util.Locale.US, "%.2f", r.highestSimilarity))
                .append(",\"verdict\":").append(JsonBuilder.quote(r.verdict))
                .append("}");
        }
        return json.append("]}").toString();
    }
}
