package Backend;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.Executors;

/**
 * Simple HTTP Server for Job Scheduling Application
 * Serves static files and handles API requests
 */
public class JobSchedulingServer {
    private static final int PORT = 5000;
    private static final String FRONTEND_DIR = "../frontend";

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", PORT), 0);
            
            // API endpoints
            server.createContext("/api/schedule", new JobSchedulingHandler());
            
            // Static file serving
            server.createContext("/", new StaticFileHandler());
            
            server.setExecutor(Executors.newCachedThreadPool());
            server.start();
            
            System.out.println("Job Scheduling Server started on http://0.0.0.0:" + PORT);
            System.out.println("Frontend: http://0.0.0.0:" + PORT);
            System.out.println("API: http://0.0.0.0:" + PORT + "/api/schedule");
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Handler for job scheduling API requests
     */
    static class JobSchedulingHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Set CORS headers
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            String method = exchange.getRequestMethod();
            
            if ("OPTIONS".equals(method)) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            
            if (!"POST".equals(method)) {
                sendJsonResponse(exchange, 405, "{\"success\": false, \"message\": \"Method not allowed\"}");
                return;
            }

            try {
                // Read request body
                String requestBody = readRequestBody(exchange);
                
                // Parse JSON input
                JobRequest request = parseJobRequest(requestBody);
                
                // Validate jobs
                JobScheduler.validateJobs(request.jobs);
                
                // Schedule jobs using greedy algorithm
                JobScheduler.SchedulingResult result = JobScheduler.scheduleJobs(request.jobs);
                
                // Create response
                String jsonResponse = createJsonResponse(result);
                
                sendJsonResponse(exchange, 200, jsonResponse);
                
            } catch (Exception e) {
                System.err.println("Error processing request: " + e.getMessage());
                e.printStackTrace();
                
                String errorResponse = String.format(
                    "{\"success\": false, \"message\": \"%s\"}", 
                    escapeJsonString(e.getMessage())
                );
                sendJsonResponse(exchange, 400, errorResponse);
            }
        }

        private String readRequestBody(HttpExchange exchange) throws IOException {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody()))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return body.toString();
            }
        }

        private JobRequest parseJobRequest(String json) throws Exception {
            // Simple JSON parsing for job requests
            // Format: {"jobs": [{"name": "...", "deadline": 1, "profit": 50.0}, ...]}
            
            JobRequest request = new JobRequest();
            request.jobs = new ArrayList<>();
            
            // Find jobs array
            int jobsStart = json.indexOf("\"jobs\"");
            if (jobsStart == -1) {
                throw new Exception("Missing 'jobs' field in request");
            }
            
            int arrayStart = json.indexOf("[", jobsStart);
            int arrayEnd = json.lastIndexOf("]");
            
            if (arrayStart == -1 || arrayEnd == -1) {
                throw new Exception("Invalid jobs array format");
            }
            
            String jobsArray = json.substring(arrayStart + 1, arrayEnd);
            
            // Split by job objects (simple approach)
            String[] jobStrings = jobsArray.split("\\}\\s*,\\s*\\{");
            
            for (String jobStr : jobStrings) {
                // Clean up job string
                jobStr = jobStr.trim();
                if (jobStr.startsWith("{")) jobStr = jobStr.substring(1);
                if (jobStr.endsWith("}")) jobStr = jobStr.substring(0, jobStr.length() - 1);
                
                if (jobStr.trim().isEmpty()) continue;
                
                // Parse job fields
                String name = extractJsonString(jobStr, "name");
                int deadline = extractJsonInt(jobStr, "deadline");
                double profit = extractJsonDouble(jobStr, "profit");
                
                request.jobs.add(new Job(name, deadline, profit));
            }
            
            return request;
        }

        private String extractJsonString(String json, String field) throws Exception {
            String pattern = "\"" + field + "\"\\s*:\\s*\"([^\"]+)\"";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(json);
            
            if (m.find()) {
                return m.group(1);
            }
            throw new Exception("Missing or invalid field: " + field);
        }

        private int extractJsonInt(String json, String field) throws Exception {
            String pattern = "\"" + field + "\"\\s*:\\s*(\\d+)";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(json);
            
            if (m.find()) {
                return Integer.parseInt(m.group(1));
            }
            throw new Exception("Missing or invalid field: " + field);
        }

        private double extractJsonDouble(String json, String field) throws Exception {
            String pattern = "\"" + field + "\"\\s*:\\s*([\\d.]+)";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(json);
            
            if (m.find()) {
                return Double.parseDouble(m.group(1));
            }
            throw new Exception("Missing or invalid field: " + field);
        }

        private String createJsonResponse(JobScheduler.SchedulingResult result) {
            StringBuilder json = new StringBuilder();
            json.append("{");
            json.append("\"success\": true,");
            json.append("\"data\": {");
            json.append("\"totalProfit\": ").append(result.getTotalProfit()).append(",");
            
            // Scheduled jobs
            json.append("\"scheduledJobs\": [");
            for (int i = 0; i < result.getScheduledJobs().size(); i++) {
                if (i > 0) json.append(",");
                Job job = result.getScheduledJobs().get(i);
                json.append("{");
                json.append("\"name\": \"").append(escapeJsonString(job.getName())).append("\",");
                json.append("\"deadline\": ").append(job.getDeadline()).append(",");
                json.append("\"profit\": ").append(job.getProfit()).append(",");
                json.append("\"timeSlot\": ").append(job.getTimeSlot());
                json.append("}");
            }
            json.append("],");
            
            // Unscheduled jobs
            json.append("\"unscheduledJobs\": [");
            for (int i = 0; i < result.getUnscheduledJobs().size(); i++) {
                if (i > 0) json.append(",");
                Job job = result.getUnscheduledJobs().get(i);
                json.append("{");
                json.append("\"name\": \"").append(escapeJsonString(job.getName())).append("\",");
                json.append("\"deadline\": ").append(job.getDeadline()).append(",");
                json.append("\"profit\": ").append(job.getProfit());
                json.append("}");
            }
            json.append("]");
            
            json.append("}");
            json.append("}");
            
            return json.toString();
        }

        private String escapeJsonString(String str) {
            if (str == null) return "";
            return str.replace("\\", "\\\\")
                      .replace("\"", "\\\"")
                      .replace("\n", "\\n")
                      .replace("\r", "\\r")
                      .replace("\t", "\\t");
        }

        private void sendJsonResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            byte[] bytes = response.getBytes();
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    /**
     * Handler for serving static files
     */
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            
            // Default to index.html
            if ("/".equals(path)) {
                path = "/index.html";
            }
            
            // Security: prevent directory traversal
            if (path.contains("..")) {
                exchange.sendResponseHeaders(403, -1);
                return;
            }
            
            Path filePath = Paths.get(FRONTEND_DIR + path);
            
            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            
            // Determine content type
            String contentType = getContentType(path);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            
            // Send file
            byte[] fileBytes = Files.readAllBytes(filePath);
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }

        private String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html";
            if (path.endsWith(".css")) return "text/css";
            if (path.endsWith(".js")) return "application/javascript";
            if (path.endsWith(".json")) return "application/json";
            if (path.endsWith(".png")) return "image/png";
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
            if (path.endsWith(".gif")) return "image/gif";
            if (path.endsWith(".svg")) return "image/svg+xml";
            return "text/plain";
        }
    }

    /**
     * Simple request wrapper class
     */
    static class JobRequest {
        List<Job> jobs;
    }
}