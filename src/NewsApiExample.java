import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class NewsApiExample {

  private static final String API_KEY = "YOUR_API_KEY"; // newsapi.org에서 발급
  private static final String BASE_URL = "https://newsapi.org/v2/top-headlines";

  // --- Gson 매핑용 DTO ---
  static class NewsResponse {
    String status;
    int totalResults;
    List<Article> articles;
  }

  static class Article {
    Source source;
    String author;
    String title;
    String description;
    String url;
    @SerializedName("publishedAt")
    String publishedAt;
  }

  static class Source {
    String id;
    String name;
  }

  // --- HTTP 요청 ---
  private static String fetchJson(String urlString) throws Exception {
    HttpURLConnection conn = (HttpURLConnection) URI.create(urlString).toURL().openConnection();
    conn.setRequestMethod("GET");
//    conn.setRequestProperty("X-Api-Key", API_KEY);
    conn.setConnectTimeout(5000);
    conn.setReadTimeout(5000);

    int status = conn.getResponseCode();
    if (status != 200) {
      throw new RuntimeException("HTTP " + status + ": " + conn.getResponseMessage());
    }

    StringBuilder sb = new StringBuilder();
    try (BufferedReader br = new BufferedReader(
        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
      String line;
      while ((line = br.readLine()) != null) {
        sb.append(line);
      }
    } finally {
      conn.disconnect();
    }
    return sb.toString();
  }

  // --- 기사 출력 ---
  private static void printArticles(List<Article> articles) {
    for (int i = 0; i < articles.size(); i++) {
      Article a = articles.get(i);
      System.out.println("──────────────────────────────────────");
      System.out.printf("[%d] %s%n", i + 1, a.title);
      System.out.printf("    출처: %s | 작성자: %s%n",
          a.source != null ? a.source.name : "N/A",
          a.author != null ? a.author : "N/A");
      System.out.printf("    일시: %s%n", a.publishedAt);
      System.out.printf("    요약: %s%n",
          a.description != null ? a.description : "(없음)");
      System.out.printf("    링크: %s%n", a.url);
    }
    System.out.println("──────────────────────────────────────");
  }

  public static void main(String[] args) {
    String query = args.length > 0 ? args[0] : "technology";
    int pageSize = 5;

    try {
      String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
//      String url = String.format("%s?q=%s&pageSize=%d&sortBy=publishedAt",
//          BASE_URL, encoded, pageSize);
      String url = BASE_URL;

      System.out.printf("'%s' 관련 최신 뉴스 %d건 조회 중...%n%n", query, pageSize);

      String json = fetchJson(url);

      Gson gson = new Gson();
      NewsResponse response = gson.fromJson(json, NewsResponse.class);

      if (!"ok".equals(response.status)) {
        System.err.println("API 응답 오류: status=" + response.status);
        return;
      }

      System.out.printf("전체 결과: %d건 (상위 %d건 표시)%n", response.totalResults, pageSize);
      printArticles(response.articles);

    } catch (Exception e) {
      System.err.println("오류 발생: " + e.getMessage());
      e.printStackTrace();
    }
  }
}
