package plagiarism.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import plagiarism.model.ComparisonResult;
import plagiarism.model.Document;
//hello
/**
 * DAO = "Data Access Object": the ONLY class that runs SQL on the history table.
 *
 * The history is SHARED: every comparison made by anyone on this server is
 * saved in one table, and everyone sees the same list.
 *
 * PreparedStatement with "?" placeholders is used for every value, so text
 * coming from users (file names) can never change the SQL (no SQL injection).
 */
public class HistoryDAO {

    public static final int MAX_ROWS = 50;

    private HistoryDAO() {
    }

    /** One row of the history table. */
    public static class Entry {
        public final String date;
        public final String reportName;
        public final int documentCount;
        public final String documentNames;
        public final String mostSimilarPair;
        public final double highestSimilarity;
        public final String verdict;

        Entry(String date, String reportName, int documentCount, String documentNames,
              String mostSimilarPair, double highestSimilarity, String verdict) {
            this.date = date;
            this.reportName = reportName;
            this.documentCount = documentCount;
            this.documentNames = documentNames;
            this.mostSimilarPair = mostSimilarPair;
            this.highestSimilarity = highestSimilarity;
            this.verdict = verdict;
        }
    }

    /** Saves a summary of one comparison. results must be sorted, most similar first. */
    public static void save(String reportName, List<Document> documents, List<ComparisonResult> results)
            throws SQLException {
        ComparisonResult top = results.get(0);
        String names = documents.stream().map(Document::getName).collect(Collectors.joining(" | "));
        String pair = top.getDocumentA().getName() + " vs " + top.getDocumentB().getName();

        String sql = "INSERT INTO comparison_history (report_name, document_count, document_names,"
                + " most_similar_pair, highest_similarity, verdict) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reportName);
            ps.setInt(2, documents.size());
            ps.setString(3, names);
            ps.setString(4, cut(pair, 600));
            ps.setDouble(5, top.getOverallSimilarity());
            ps.setString(6, top.getVerdict());
            ps.executeUpdate();
        }
    }

    /** The newest MAX_ROWS comparisons, newest first. */
    public static List<Entry> findRecent() throws SQLException {
        String sql = "SELECT created_at, report_name, document_count, document_names,"
                + " most_similar_pair, highest_similarity, verdict"
                + " FROM comparison_history ORDER BY id DESC LIMIT ?";
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss");
        List<Entry> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, MAX_ROWS);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Entry(
                            format.format(rs.getTimestamp("created_at")),
                            rs.getString("report_name"),
                            rs.getInt("document_count"),
                            rs.getString("document_names"),
                            rs.getString("most_similar_pair"),
                            rs.getDouble("highest_similarity"),
                            rs.getString("verdict")));
                }
            }
        }
        return rows;
    }

    /** Deletes the whole shared history. */
    public static void deleteAll() throws SQLException {
        try (Connection conn = DatabaseManager.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM comparison_history");
        }
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }
}
