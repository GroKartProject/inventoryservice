package freshcart.inventory.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import freshcart.inventory.model.Inventory;
import freshcart.inventory.service.InventoryService;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {

	private MockMvc mockMvc;

	@Mock
	private InventoryService inventoryService;

	@InjectMocks
	private InventoryController inventoryController;

	private Inventory stock;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(inventoryController).build();

		stock = new Inventory();
		stock.setProductId(1L);
		stock.setAvailableQuantity(100);
		stock.setLastUpdated(LocalDateTime.now());
	}

	@Test
	@DisplayName("POST /inventory: Initializes stock record")
	void testCreateInventory() throws Exception {
		when(inventoryService.createInventory(any(Inventory.class))).thenReturn(stock);

		String json = """
				{
					"productId": 1,
					"availableQuantity": 100
				}
				""";

		mockMvc.perform(post("/inventory")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productId").value(1))
				.andExpect(jsonPath("$.availableQuantity").value(100));
	}

	@Test
	@DisplayName("GET /inventory: Retrieves all inventory records")
	void testGetAllInventory() throws Exception {
		when(inventoryService.getAllInventory()).thenReturn(List.of(stock));

		mockMvc.perform(get("/inventory"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].productId").value(1))
				.andExpect(jsonPath("$[0].availableQuantity").value(100));
	}

	@Test
	@DisplayName("GET /inventory/{productId}: Retrieves inventory for specific product")
	void testGetInventoryByProductId() throws Exception {
		when(inventoryService.getInventoryByProductId(1L)).thenReturn(stock);

		mockMvc.perform(get("/inventory/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productId").value(1))
				.andExpect(jsonPath("$.availableQuantity").value(100));
	}

	@Test
	@DisplayName("PUT /inventory/{productId}: Restocks inventory")
	void testUpdateInventory() throws Exception {
		Inventory updated = new Inventory();
		updated.setProductId(1L);
		updated.setAvailableQuantity(150);

		when(inventoryService.updateInventory(eq(1L), any(Inventory.class))).thenReturn(updated);

		String json = """
				{
					"availableQuantity": 150
				}
				""";

		mockMvc.perform(put("/inventory/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.availableQuantity").value(150));
	}

	@Test
	@DisplayName("POST /inventory/{productId}/reserve: Decrements stock during checkout")
	void testReserve() throws Exception {
		Map<String, Object> resp = Map.of(
				"status", "success",
				"inventory", stock
		);
		when(inventoryService.reserve(1L, 5)).thenReturn(resp);

		String json = """
				{
					"quantity": 5
				}
				""";

		mockMvc.perform(post("/inventory/1/reserve")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("success"));
	}

	@Test
	@DisplayName("POST /inventory/{productId}/release: Restores stock on order cancellation")
	void testRelease() throws Exception {
		Map<String, Object> resp = Map.of(
				"status", "success",
				"inventory", stock
		);
		when(inventoryService.release(1L, 5)).thenReturn(resp);

		String json = """
				{
					"quantity": 5
				}
				""";

		mockMvc.perform(post("/inventory/1/release")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("success"));
	}
}
