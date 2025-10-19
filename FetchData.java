import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class FetchData {
    public static void main(String[] args) {
        String datasetId = "d_af948e3f29cd12bc8b0caea19ae68286";
        String url = "https://api-open.data.gov.sg/v1/public/api/datasets/" + datasetId + "/poll-download";

        HttpClient client = HttpClient.newHttpClient();

        try {
            HttpRequest initialRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .build();

            CompletableFuture<HttpResponse<String>> initialResponse = client.sendAsync(initialRequest, HttpResponse.BodyHandlers.ofString());

            initialResponse.thenCompose(response -> {
                if (response.statusCode() != 200 && response.statusCode() != 201) {
                    System.err.println("Status code: " + response.statusCode());
                    System.err.println("Response body: " + response.body());
                    throw new RuntimeException("Failed to fetch poll-download data");
                }
                String body = response.body();

                // Extract "code"
                int codeIdx = body.indexOf("\"code\":");
                int code = -1;
                if (codeIdx != -1) {
                    int codeStart = codeIdx + 7;
                    int codeEnd = body.indexOf(",", codeStart);
                    if (codeEnd == -1) codeEnd = body.length();
                    String codeStr = body.substring(codeStart, codeEnd).replaceAll("[^0-9]", "");
                    try { code = Integer.parseInt(codeStr); } catch (Exception e) { code = -1; }
                }
                if (code != 0) {
                    // Extract "errMsg"
                    int errIdx = body.indexOf("\"errMsg\":\"");
                    String errMsg = "Unknown error";
                    if (errIdx != -1) {
                        int errStart = errIdx + 10;
                        int errEnd = body.indexOf("\"", errStart);
                        if (errEnd != -1) {
                            errMsg = body.substring(errStart, errEnd);
                        }
                    }
                    throw new RuntimeException(errMsg);
                }

                // Extract "url"
                int urlIdx = body.indexOf("\"url\":\"");
                String fetchUrl = null;
                if (urlIdx != -1) {
                    int urlStart = urlIdx + 7;
                    int urlEnd = body.indexOf("\"", urlStart);
                    if (urlEnd != -1) {
                        fetchUrl = body.substring(urlStart, urlEnd);
                    }
                }
                if (fetchUrl == null) throw new RuntimeException("No url found in response");

                HttpRequest dataRequest = HttpRequest.newBuilder()
                        .uri(URI.create(fetchUrl))
                        .build();

                return client.sendAsync(dataRequest, HttpResponse.BodyHandlers.ofString());
            }).thenAccept(dataResponse -> {
                if (dataResponse.statusCode() != 200) {
                    throw new RuntimeException("Failed to fetch inner data");
                }
                System.out.println(dataResponse.body());
            }).join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}