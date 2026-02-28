import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.Optional;

public class HotelReservationServer {
    private static final int PORT = 5000;
    
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/reservations", new ReservationHandler());
        server.createContext("/api/reservations/", new ReservationDetailHandler());
        
        server.setExecutor(null);
        server.start();
        
        System.out.println("Ocean View Resort Reservation Server started on port " + PORT);
        System.out.println("Open http://localhost:" + PORT + " in your browser");
    }
    
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            
            String filePath = "public" + path;
            File file = new File(filePath);
            
            if (file.exists() && file.isFile()) {
                String contentType = getContentType(filePath);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, file.length());
                
                try (OutputStream os = exchange.getResponseBody();
                     FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, bytesRead);
                    }
                }
            } else {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
        
        private String getContentType(String filePath) {
            if (filePath.endsWith(".html")) return "text/html";
            if (filePath.endsWith(".css")) return "text/css";
            if (filePath.endsWith(".js")) return "application/javascript";
            if (filePath.endsWith(".json")) return "application/json";
            return "text/plain";
        }
    }
    
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                String requestBody = new BufferedReader(new InputStreamReader(exchange.getRequestBody()))
                        .lines().collect(Collectors.joining("\n"));
                
                String username = extractValue(requestBody, "username");
                String password = extractValue(requestBody, "password");
                
                String response;
                int statusCode;
                
                if (AuthenticationService.authenticate(username, password)) {
                    response = "{\"success\": true, \"message\": \"Login successful\", \"user\": \"" + username + "\"}";
                    statusCode = 200;
                } else {
                    response = "{\"success\": false, \"message\": \"Invalid username or password\"}";
                    statusCode = 401;
                }
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(statusCode, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
        
        private String extractValue(String json, String key) {
            String pattern = "\"" + key + "\":\"";
            int start = json.indexOf(pattern);
            if (start == -1) return "";
            start += pattern.length();
            int end = json.indexOf("\"", start);
            return json.substring(start, end);
        }
    }
    
    static class ReservationHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                String requestBody = new BufferedReader(new InputStreamReader(exchange.getRequestBody()))
                        .lines().collect(Collectors.joining("\n"));
                
                Reservation reservation = parseReservationFromJson(requestBody);
                
                String response;
                int statusCode;
                
                if (ReservationService.addReservation(reservation)) {
                    response = "{\"success\": true, \"message\": \"Reservation added successfully\"}";
                    statusCode = 200;
                } else {
                    response = "{\"success\": false, \"message\": \"Failed to add reservation. Reservation number may already exist or dates are invalid.\"}";
                    statusCode = 400;
                }
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(statusCode, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
        
        private Reservation parseReservationFromJson(String json) {
            String reservationNumber = extractValue(json, "reservationNumber");
            String guestName = extractValue(json, "guestName");
            String address = extractValue(json, "address");
            String contactNumber = extractValue(json, "contactNumber");
            String roomType = extractValue(json, "roomType");
            LocalDate checkInDate = LocalDate.parse(extractValue(json, "checkInDate"));
            LocalDate checkOutDate = LocalDate.parse(extractValue(json, "checkOutDate"));
            
            return new Reservation(reservationNumber, guestName, address, contactNumber, 
                                 roomType, checkInDate, checkOutDate);
        }
        
        private String extractValue(String json, String key) {
            String pattern = "\"" + key + "\":\"";
            int start = json.indexOf(pattern);
            if (start == -1) return "";
            start += pattern.length();
            int end = json.indexOf("\"", start);
            return json.substring(start, end);
        }
    }
    
    static class ReservationDetailHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                String path = exchange.getRequestURI().getPath();
                String[] pathParts = path.split("/");
                
                // Handle /api/reservations/{reservationNumber}
                if (pathParts.length >= 4 && "reservations".equals(pathParts[2])) {
                    String reservationNumber = pathParts[3];
                    
                    // Check if it's a bill request: /api/reservations/{reservationNumber}/bill
                    if (pathParts.length >= 5 && "bill".equals(pathParts[4])) {
                        handleBillRequest(exchange, reservationNumber);
                    } else {
                        // Regular reservation detail request: /api/reservations/{reservationNumber}
                        handleReservationDetailRequest(exchange, reservationNumber);
                    }
                }
            }
        }
        
        private void handleReservationDetailRequest(HttpExchange exchange, String reservationNumber) throws IOException {
            Optional<Reservation> reservation = ReservationService.getReservation(reservationNumber);
            
            if (reservation.isPresent()) {
                Reservation r = reservation.get();
                String response = String.format(
                    "{\"reservationNumber\":\"%s\",\"guestName\":\"%s\",\"address\":\"%s\",\"contactNumber\":\"%s\",\"roomType\":\"%s\",\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
                    r.getReservationNumber(), r.getGuestName(), r.getAddress(), 
                    r.getContactNumber(), r.getRoomType(), r.getCheckInDate(), r.getCheckOutDate()
                );
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            } else {
                String response = "{\"success\": false, \"message\": \"Reservation not found\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
        
        private void handleBillRequest(HttpExchange exchange, String reservationNumber) throws IOException {
            Optional<Reservation> reservation = ReservationService.getReservation(reservationNumber);
            
            if (reservation.isPresent()) {
                Reservation r = reservation.get();
                String response = String.format(
                    "{\"reservationNumber\":\"%s\",\"guestName\":\"%s\",\"roomType\":\"%s\",\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"numberOfNights\":%d,\"roomRate\":%.2f,\"totalAmount\":%.2f}",
                    r.getReservationNumber(), r.getGuestName(), r.getRoomType(), 
                    r.getCheckInDate(), r.getCheckOutDate(), r.getNumberOfNights(), 
                    r.getRoomRate(), r.getTotalAmount()
                );
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            } else {
                String response = "{\"success\": false, \"message\": \"Reservation not found\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
    }
}
