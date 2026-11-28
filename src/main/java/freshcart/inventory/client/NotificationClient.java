package freshcart.inventory.client;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Inter-service client: Inventory Service -> Stock Refill Notification Service.
 * Load-balanced via Eureka logical name "stockrefillnotificationservice".
 */
@Component
public class NotificationClient {

	private static final String NOTIFICATION_BASE_URL = "http://stockrefillnotificationservice/notifications";

	private final RestTemplate restTemplate;

	public NotificationClient(RestTemplate restTemplate) {
		this.restTemplate = restTemplate;
	}

	public void triggerLowStockAlert(Long productId, Integer currentQuantity, Integer threshold) {
		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);

			Map<String, Object> body = new HashMap<>();
			body.put("productId", productId);
			body.put("currentQuantity", currentQuantity);
			body.put("threshold", threshold);

			HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
			restTemplate.postForEntity(NOTIFICATION_BASE_URL + "/trigger-low-stock", request, Map.class);
		} catch (Exception e) {
			// Non-blocking log: notification failure should not abort inventory transaction
			System.err.println("Notice: Could not dispatch low stock notification: " + e.getMessage());
		}
	}

	public void triggerStockReplenished(Long productId, Integer newQuantity) {
		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);

			Map<String, Object> body = new HashMap<>();
			body.put("productId", productId);
			body.put("newQuantity", newQuantity);

			HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
			restTemplate.postForEntity(NOTIFICATION_BASE_URL + "/trigger-restocked", request, Map.class);
		} catch (Exception e) {
			System.err.println("Notice: Could not dispatch stock replenished notification: " + e.getMessage());
		}
	}
}
