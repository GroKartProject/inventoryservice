package freshcart.inventory.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import freshcart.inventory.client.NotificationClient;
import freshcart.inventory.model.Inventory;
import freshcart.inventory.repository.InventoryRepository;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

	@Mock
	private InventoryRepository inventoryRepository;

	@Mock
	private NotificationClient notificationClient;

	@InjectMocks
	private InventoryService inventoryService;

	private Inventory stockMilk;

	@BeforeEach
	void setUp() {
		stockMilk = new Inventory();
		stockMilk.setProductId(1L);
		stockMilk.setAvailableQuantity(100);
		stockMilk.setLastUpdated(LocalDateTime.now());
	}

	@Test
	@DisplayName("createInventory: Successfully initializes inventory")
	void testCreateInventory() {
		when(inventoryRepository.save(any(Inventory.class))).thenReturn(stockMilk);

		Inventory saved = inventoryService.createInventory(stockMilk);
		assertNotNull(saved);
		assertEquals(100, saved.getAvailableQuantity());
		verify(inventoryRepository, times(1)).save(stockMilk);
	}

	@Test
	@DisplayName("getAllInventory: Returns list of all inventory records")
	void testGetAllInventory() {
		when(inventoryRepository.findAll()).thenReturn(List.of(stockMilk));

		List<Inventory> list = inventoryService.getAllInventory();
		assertEquals(1, list.size());
		assertEquals(1L, list.get(0).getProductId());
	}

	@Test
	@DisplayName("getInventoryByProductId: Found existing inventory")
	void testGetInventoryByProductId_Found() {
		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));

		Object result = inventoryService.getInventoryByProductId(1L);
		assertTrue(result instanceof Inventory);
		assertEquals(100, ((Inventory) result).getAvailableQuantity());
	}

	@Test
	@DisplayName("getInventoryByProductId: Not found returns error map")
	void testGetInventoryByProductId_NotFound() {
		when(inventoryRepository.findById(999L)).thenReturn(Optional.empty());

		Object result = inventoryService.getInventoryByProductId(999L);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("error", map.get("status"));
	}

	@Test
	@DisplayName("updateInventory: Successfully updates stock quantity")
	void testUpdateInventory_Success() {
		Inventory updated = new Inventory();
		updated.setAvailableQuantity(150);

		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));
		when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

		Object result = inventoryService.updateInventory(1L, updated);
		assertTrue(result instanceof Inventory);
		assertEquals(150, ((Inventory) result).getAvailableQuantity());
		verify(notificationClient, times(1)).triggerStockReplenished(1L, 150);
	}

	@Test
	@DisplayName("reserve: Triggers low stock notification when stock falls to 10 or below")
	void testReserve_TriggersLowStockNotification() {
		stockMilk.setAvailableQuantity(15);
		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));
		when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

		inventoryService.reserve(1L, 7); // remaining: 8 <= 10

		verify(notificationClient, times(1)).triggerLowStockAlert(1L, 8, 10);
	}

	@Test
	@DisplayName("reserve: Decrements stock when sufficient quantity is available")
	void testReserve_Success() {
		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));
		when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

		Object result = inventoryService.reserve(1L, 10);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("success", map.get("status"));
		assertEquals(90, ((Inventory) map.get("inventory")).getAvailableQuantity());
	}

	@Test
	@DisplayName("reserve: Fails when requested quantity exceeds available stock")
	void testReserve_InsufficientStock() {
		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));

		Object result = inventoryService.reserve(1L, 999);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("error", map.get("status"));
		assertTrue(map.get("message").toString().contains("Insufficient stock"));
		verify(inventoryRepository, never()).save(any(Inventory.class));
	}

	@Test
	@DisplayName("reserve: Fails when product inventory record does not exist")
	void testReserve_ProductNotFound() {
		when(inventoryRepository.findById(999L)).thenReturn(Optional.empty());

		Object result = inventoryService.reserve(999L, 5);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("error", map.get("status"));
		verify(inventoryRepository, never()).save(any(Inventory.class));
	}

	@Test
	@DisplayName("release: Restores/increments stock when order is cancelled")
	void testRelease_Success() {
		when(inventoryRepository.findById(1L)).thenReturn(Optional.of(stockMilk));
		when(inventoryRepository.save(any(Inventory.class))).thenAnswer(i -> i.getArgument(0));

		Object result = inventoryService.release(1L, 10);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("success", map.get("status"));
		assertEquals(110, ((Inventory) map.get("inventory")).getAvailableQuantity());
	}

	@Test
	@DisplayName("release: Fails when product inventory record does not exist")
	void testRelease_ProductNotFound() {
		when(inventoryRepository.findById(999L)).thenReturn(Optional.empty());

		Object result = inventoryService.release(999L, 5);
		assertTrue(result instanceof Map);
		@SuppressWarnings("unchecked")
		Map<String, Object> map = (Map<String, Object>) result;
		assertEquals("error", map.get("status"));
	}
}
