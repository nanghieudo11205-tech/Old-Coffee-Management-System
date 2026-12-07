package com.qlcafe.backend.service;

import com.qlcafe.backend.dto.OrderDetailRequest;
import com.qlcafe.backend.dto.OrderRequest;
import com.qlcafe.backend.dto.OrderUpdateRequest;
import com.qlcafe.backend.entity.Account;
import com.qlcafe.backend.entity.CafeTable;
import com.qlcafe.backend.entity.Order;
import com.qlcafe.backend.entity.OrderDetail;
import com.qlcafe.backend.entity.Product;
import com.qlcafe.backend.repository.AccountRepository;
import com.qlcafe.backend.repository.CafeTableRepository;
import com.qlcafe.backend.repository.OrderDetailRepository;
import com.qlcafe.backend.repository.OrderRepository;
import com.qlcafe.backend.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderDetailRepository orderDetailRepository;

    @Mock
    private CafeTableRepository cafeTableRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private OrderService orderService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createOrder_shouldCreatePendingOrderCalculateTotalAndOccupyTable() {
        CafeTable table = new CafeTable(1, "Bàn 1", "AVAILABLE");
        Product coffee = new Product(10, "Cà phê Đen Đá", 25000.0, null, null, true);
        Product tea = new Product(11, "Trà Đào", 45000.0, null, null, true);

        OrderDetailRequest item1 = new OrderDetailRequest();
        item1.setProductId(10);
        item1.setQuantity(2);

        OrderDetailRequest item2 = new OrderDetailRequest();
        item2.setProductId(11);
        item2.setQuantity(1);

        OrderRequest request = new OrderRequest();
        request.setTableId(1);
        request.setDetails(List.of(item1, item2));

        Account staff = new Account(5, "staff01", "hashed", "STAFF");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("staff01", null)
        );

        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(table));
        when(accountRepository.findByUsername("staff01")).thenReturn(Optional.of(staff));
        when(productRepository.findById(10)).thenReturn(Optional.of(coffee));
        when(productRepository.findById(11)).thenReturn(Optional.of(tea));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderDetailRepository.save(any(OrderDetail.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(request);

        assertEquals("PENDING", result.getStatus());
        assertEquals("OCCUPIED", table.getStatus());
        assertEquals(95000.0, result.getTotalAmount());
        assertEquals(staff, result.getAccount());
        assertNotNull(result.getCreatedAt());
        verify(cafeTableRepository).save(table);
        verify(orderDetailRepository, times(2)).save(any(OrderDetail.class));
        verify(orderRepository, times(2)).save(any(Order.class));
    }

    @Test
    void checkout_shouldMarkOrderPaidAndReleaseTable() {
        CafeTable table = new CafeTable(2, "Bàn 2", "OCCUPIED");
        Order order = new Order();
        order.setId(100);
        order.setStatus("PENDING");
        order.setCafeTable(table);

        when(orderRepository.findById(100)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.checkout(100);

        assertEquals("PAID", result.getStatus());
        assertEquals("AVAILABLE", table.getStatus());
        verify(cafeTableRepository).save(table);
        verify(orderRepository).save(order);
    }

    @Test
    void updateOrder_shouldReleaseOldTableAndOccupyNewTableWhenPending() {
        CafeTable oldTable = new CafeTable(1, "Bàn 1", "OCCUPIED");
        CafeTable newTable = new CafeTable(2, "Bàn 2", "AVAILABLE");
        Order order = new Order();
        order.setId(50);
        order.setStatus("PENDING");
        order.setCafeTable(oldTable);
        order.setOrderDetails(new ArrayList<>());

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setTableId(2);
        request.setStatus("PENDING");

        when(orderRepository.findById(50)).thenReturn(Optional.of(order));
        when(cafeTableRepository.findById(2)).thenReturn(Optional.of(newTable));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateOrder(50, request);

        assertEquals("AVAILABLE", oldTable.getStatus());
        assertEquals("OCCUPIED", newTable.getStatus());
        assertEquals(newTable, result.getCafeTable());
    }

    @Test
    void updateOrder_shouldReleaseTableAndRecalculateTotalWhenCancelledWithNewDetails() {
        CafeTable table = new CafeTable(3, "Bàn 3", "OCCUPIED");
        Product latte = new Product(20, "Latte", 50000.0, null, null, true);

        Order existingOrder = new Order();
        existingOrder.setId(60);
        existingOrder.setStatus("PENDING");
        existingOrder.setCafeTable(table);
        existingOrder.setOrderDetails(new ArrayList<>());

        OrderDetailRequest detailReq = new OrderDetailRequest();
        detailReq.setProductId(20);
        detailReq.setQuantity(3);

        OrderUpdateRequest request = new OrderUpdateRequest();
        request.setStatus("CANCELLED");
        request.setDetails(List.of(detailReq));

        when(orderRepository.findById(60)).thenReturn(Optional.of(existingOrder));
        when(productRepository.findById(20)).thenReturn(Optional.of(latte));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.updateOrder(60, request);

        assertEquals("CANCELLED", result.getStatus());
        assertEquals("AVAILABLE", table.getStatus());
        assertEquals(150000.0, result.getTotalAmount());
        assertEquals(1, result.getOrderDetails().size());
    }

    @Test
    void deleteOrder_shouldReleaseTableWhenOrderWasPending() {
        CafeTable table = new CafeTable(4, "Bàn 4", "OCCUPIED");
        Order order = new Order();
        order.setId(70);
        order.setStatus("PENDING");
        order.setCafeTable(table);

        when(orderRepository.findById(70)).thenReturn(Optional.of(order));

        orderService.deleteOrder(70);

        assertEquals("AVAILABLE", table.getStatus());
        verify(cafeTableRepository).save(table);
        verify(orderRepository).delete(order);
    }

    @Test
    void getOrderById_shouldThrowWhenNotFound() {
        when(orderRepository.findById(999)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class, () -> orderService.getOrderById(999));

        assertEquals("Không tìm thấy đơn hàng với ID: 999", ex.getMessage());
    }
}
